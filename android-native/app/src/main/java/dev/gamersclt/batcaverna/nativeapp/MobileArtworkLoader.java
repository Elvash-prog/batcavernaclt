package dev.gamersclt.batcaverna.nativeapp;
import android.widget.ImageView;
import android.util.LruCache;
import org.json.JSONObject;
import java.lang.ref.WeakReference;
import java.util.*;
/** Public catalogue art is selected locally; never writes the shared library cover. */
final class MobileArtworkLoader {
 private static final class Target {final WeakReference<ImageView> view;final String fallback;final Object ticket;Target(ImageView image,String source){view=new WeakReference<>(image);fallback=source;ticket=image.getTag();}}
 private static final LruCache<String,String> CACHE=new LruCache<>(128);
 private static final Map<String,List<Target>> PENDING=new HashMap<>();
 private static final long MISS_RETRY_MS=30*60*1000L;
 private static final LruCache<String,Long> MISSES=new LruCache<>(256);
 /** Último recurso: a arte atual na Steam pelo App ID; depois, os metadados da IGDB. */
 static String steamArtChoice(JSONObject row,boolean vertical){if(row==null)return "";String poster=row.optString("poster"),landscape=row.optString("landscape");String source=vertical?(poster.isEmpty()?landscape:poster):(landscape.isEmpty()?poster:landscape);return CoverPolicy.publicUrl(source)?source:"";}
 private static void steamFallback(ImageView image,JSONObject item,boolean vertical){
  String appid=item.optString("steam_appid");boolean byApp=appid.matches("[1-9][0-9]{0,9}");
  String key=byApp?"steamart:"+appid+":"+vertical:"steam:"+SteamMetadataPolicy.key(item.optString("nome"));String cached=CACHE.get(key);
  if(cached!=null){if(!cached.isEmpty())AccountImageLoader.loadArtwork(image,cached,item.optString("capa"));return;}
  List<Target> waiting=PENDING.get(key);if(waiting!=null){waiting.add(new Target(image,item.optString("capa")));return;}
  waiting=new ArrayList<>();waiting.add(new Target(image,item.optString("capa")));PENDING.put(key,waiting);
  android.content.SharedPreferences prefs=SessionPreferences.get(image.getContext());String owner=prefs.getString("user_id","");
  AccountRepository repo=new AccountRepository(image.getContext());
  AccountRepository.Callback igdb=(rows,error)->{List<Target> targets=PENDING.remove(key);if(error!=null||rows==null)return;JSONObject game=rows.optJSONObject(0);String source=game==null?"":game.optString("capa");if(!CoverPolicy.publicUrl(source))source="";CACHE.put(key,source);if(targets!=null&&!source.isEmpty())for(Target target:targets){ImageView view=target.view.get();if(view!=null&&view.isAttachedToWindow()&&view.getTag()==target.ticket)AccountImageLoader.loadArtwork(view,source,target.fallback);}};
  if(!byApp){repo.steamMetadata(item,igdb);return;}
  repo.steamArt(appid,(rows,error)->{
   String source=error==null&&rows!=null?steamArtChoice(rows.optJSONObject(0),vertical):"";
   if(source.isEmpty()){repo.steamMetadata(item,igdb);return;}
   CACHE.put(key,source);if(owner.equals(prefs.getString("user_id",""))){remember(prefs,owner,choiceKey(item,false,vertical),source);MISSES.remove(owner+":"+choiceKey(item,false,vertical));}
   List<Target> targets=PENDING.remove(key);if(targets!=null)for(Target target:targets){ImageView view=target.view.get();if(view!=null&&view.isAttachedToWindow()&&view.getTag()==target.ticket)AccountImageLoader.loadArtwork(view,source,target.fallback);}
  });
 }
 private static String choiceKey(JSONObject item,boolean media,boolean vertical){return new org.json.JSONArray().put(media).put(item.optString("tipo")).put(item.optString("nome")).put(item.optString("ano")).put(item.optString("steam_appid")).put(item.optString("capa")).put(vertical).toString();}
 private static String saved(android.content.SharedPreferences prefs,String owner,String key){try{return new JSONObject(prefs.getString("artwork_choices_v3:"+owner,"{}")).optString(key,null);}catch(Exception error){return null;}}
 private static void remember(android.content.SharedPreferences prefs,String owner,String key,String source){try{JSONObject choices=new JSONObject(prefs.getString("artwork_choices_v3:"+owner,"{}"));choices.put(key,source);while(choices.length()>512)choices.remove(choices.keys().next());prefs.edit().putString("artwork_choices_v3:"+owner,choices.toString()).apply();}catch(Exception ignored){}}
 private static void display(ImageView image,JSONObject item,boolean media,boolean vertical,String source){if(source!=null&&!source.isEmpty())AccountImageLoader.loadArtwork(image,source,item.optString("capa"));else AccountImageLoader.loadMobile(image,item.optString("capa"),media?"":item.optString("steam_appid"),vertical,media?null:()->steamFallback(image,item,vertical));}
 private static final java.util.regex.Pattern STEAM_CDN=java.util.regex.Pattern.compile("^https://(?:shared|cdn)\\.(?:akamai|cloudflare|fastly)\\.steamstatic\\.com/|^https://steamcdn-a\\.akamaihd\\.net/");
 /** Faz as linhas achadas pelo nome curto valerem para o nome completo salvo na biblioteca. */
 private static org.json.JSONArray renamed(org.json.JSONArray rows,String from,String to){org.json.JSONArray out=new org.json.JSONArray();for(int i=0;i<rows.length();i++){org.json.JSONObject row=rows.optJSONObject(i);if(row==null)continue;try{org.json.JSONObject copy=new org.json.JSONObject(row.toString());if(MobileCoverPolicy.titleKey(copy.optString("name",copy.optString("nome"))).equals(MobileCoverPolicy.titleKey(from)))copy.put("name",to);out.put(copy);}catch(org.json.JSONException ignored){}}return out;}
 interface SelectedImage {void display(ImageView image,String source);}
 // A capa salva pode ter saído do ar (a Steam mudou o endereço de muitas artes): se ela
 // falhar, procura outra pelo nome e App ID, sem alterar o que está salvo.
 /** Só nos testes visuais: não baixa artes (capas enormes derrubam a GPU simulada do emulador). */
 static volatile boolean previewOffline;
 static void load(ImageView image,JSONObject item,boolean media,boolean vertical){if(previewOffline)return;SensitiveCover.load(image,item,()->{String capa=item.optString("capa");
  if(capa.trim().isEmpty()||capa.equals("null")){load(image,item,media,vertical,AccountImageLoader::load);return;}
  // Capa da Steam gravada na importação: a capa principal vem da IGDB (a da Steam fica de reserva).
  // SteamGridDB, IGDB e imagens enviadas continuam valendo como escolha manual.
  if(!media&&STEAM_CDN.matcher(capa).find()){lookup(image,item,media,vertical);return;}
  AccountImageLoader.loadMobile(image,capa,media?"":item.optString("steam_appid"),vertical,()->lookup(image,item,media,vertical));});}
 static void load(ImageView image,JSONObject item,boolean media,boolean vertical,SelectedImage selected){
  String fallback=item.optString("capa");
  if(!fallback.trim().isEmpty()&&!fallback.equals("null")){selected.display(image,fallback);return;}
  lookup(image,item,media,vertical);
 }
 /** Escolhe a arte pela busca (Steam, IGDB), guardando a escolha no aparelho. */
 static void lookup(ImageView image,JSONObject item,boolean media,boolean vertical){
  if(previewOffline)return;
  String fallback=item.optString("capa");
  android.content.SharedPreferences prefs=SessionPreferences.get(image.getContext());String owner=prefs.getString("user_id",""),choice=choiceKey(item,media,vertical),key=owner+":"+choice;
  // Escolha vazia gravada por versões antigas (ex.: busca bloqueada) não vale mais: tenta de novo.
  String cached=saved(prefs,owner,choice);if(cached!=null&&!cached.isEmpty()){display(image,item,media,vertical,cached);return;}
  // Sem arte na última busca: mostra a capa salva e só busca de novo depois de 30 minutos.
  Long missed=MISSES.get(key);if(missed!=null&&System.currentTimeMillis()-missed<MISS_RETRY_MS){display(image,item,media,vertical,"");return;}
  image.setTag(new Object());
  List<Target> waiting=PENDING.get(key);if(waiting!=null){waiting.add(new Target(image,fallback));return;}
  waiting=new ArrayList<>();waiting.add(new Target(image,fallback));PENDING.put(key,waiting);
  AccountRepository.Callback complete=(rows,error)->{
   List<Target> targets=PENDING.remove(key);if(!owner.equals(prefs.getString("user_id","")))return;
   String source="";if(error==null&&rows!=null){source=MobileCoverPolicy.artwork(rows,item.optString("nome"),item.optString("ano"),media,vertical);if(!source.isEmpty())remember(prefs,owner,choice,source);if(rows.length()==0||!rows.optJSONObject(0).optBoolean("_singleOrientation")){String other=MobileCoverPolicy.artwork(rows,item.optString("nome"),item.optString("ano"),media,!vertical);if(!other.isEmpty())remember(prefs,owner,choiceKey(item,media,!vertical),other);}}
   if(source.isEmpty())MISSES.put(key,System.currentTimeMillis());else MISSES.remove(key);
   if(targets!=null)for(Target target:targets){ImageView view=target.view.get();if(view!=null&&view.getTag()==target.ticket)display(view,item,media,vertical,source);}
  };
  AccountRepository repo=new AccountRepository(image.getContext());if(media){repo.searchMedia(item.optString("nome"),LibraryCategory.classify(item.optString("tipo")).equals("filme")?0:1,complete);return;}
  // Jogos: primeiro a IGDB; se não houver correspondência exata, a SteamGridDB.
  // Nomes como "Umbrella Corps / Biohazard Umbrella Corps" também tentam só a primeira parte.
  String full=item.optString("nome"),shortName=full.split("\\s*[/|]\\s*")[0].trim();
  repo.searchGames(full,(rows,error)->{
   if(error==null&&rows!=null&&!MobileCoverPolicy.artwork(rows,full,item.optString("ano"),false,vertical).isEmpty()){complete.done(rows,null);return;}
   if(shortName.length()>=2&&!shortName.equals(full)){repo.searchGames(shortName,(alt,e2)->{if(e2==null&&alt!=null&&!MobileCoverPolicy.artwork(alt,shortName,item.optString("ano"),false,vertical).isEmpty())complete.done(renamed(alt,shortName,full),null);else repo.searchGameArtwork(item,vertical,complete);});return;}
   repo.searchGameArtwork(item,vertical,complete);});
 }
}
