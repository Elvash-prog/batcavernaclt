package dev.gamersclt.batcaverna.nativeapp;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.net.Uri;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.*;
/** Backup da coleção (Configurações › Privacidade): exporta planilha .csv ou backup .json e restaura
 *  adicionando só os títulos que faltam — o mesmo formato do Windows. */
final class CollectionBackup {
 private CollectionBackup(){}
 static final String[] FIELDS={"categoria","tipo","nome","plataforma","status","nota","data","inicio","horas","tempo_est","conquistas","loja","ano","prioridade","onde","duracao","generos","steam_appid","preco","review","capa","capa_adulta"};
 static final String[] HEADERS={"Categoria","Tipo","Nome","Plataforma","Status","Nota","Concluído em","Começou em","Horas","Tempo estimado (h)","Conquistas (%)","Loja","Ano","Prioridade","Onde assistir","Duração","Gêneros","Steam App ID","Preço","Review","Capa","Capa adulta"};
 private static final Set<String> NUMERIC=new HashSet<>(Arrays.asList("horas","tempo_est","conquistas","preco","steam_appid","ano"));
 static String norm(String v){return Normalizer.normalize(v==null?"":v,Normalizer.Form.NFD).replaceAll("\\p{M}","").toLowerCase(Locale.ROOT).trim();}
 private static String raw(JSONObject it,String f){Object v=it.opt(f);if(v==null||v==JSONObject.NULL)return "";if(v instanceof JSONArray){JSONArray a=(JSONArray)v;StringBuilder b=new StringBuilder();for(int i=0;i<a.length();i++){if(i>0)b.append(" • ");b.append(a.optString(i));}return b.toString();}if(v instanceof Number)return String.valueOf(v).replace('.',',');return String.valueOf(v);}
 private static String cell(String s){return s.matches("(?s).*[\";\\n\\r].*")||s.startsWith(" ")||s.endsWith(" ")?"\""+s.replace("\"","\"\"")+"\"":s;}
 /** Planilha no padrão do Excel em português (";" e vírgula decimal). */
 static String toCsv(JSONArray items){StringBuilder b=new StringBuilder();for(int i=0;i<HEADERS.length;i++){if(i>0)b.append(';');b.append(HEADERS[i]);}
  for(int r=0;items!=null&&r<items.length();r++){JSONObject it=items.optJSONObject(r);if(it==null)continue;b.append("\r\n");for(int i=0;i<FIELDS.length;i++){if(i>0)b.append(';');b.append(cell(raw(it,FIELDS[i])));}}return b.toString();}
 static String toJson(JSONArray items,String exportedAt)throws JSONException{JSONArray out=new JSONArray();for(int r=0;items!=null&&r<items.length();r++){JSONObject it=items.optJSONObject(r);if(it==null)continue;JSONObject o=new JSONObject();for(String f:FIELDS)o.put(f,it.has(f)?it.opt(f):JSONObject.NULL);out.put(o);}
  return new JSONObject().put("app","BatCaverna").put("kind","collection-backup").put("version",1).put("exported_at",exportedAt).put("items",out).toString(1);}
 static List<List<String>> parseCsv(String text){
  String s=text.startsWith("\uFEFF")?text.substring(1):text;String first=s.split("\r?\n",2)[0];int semis=first.length()-first.replace(";","").length(),commas=first.length()-first.replace(",","").length();char sep=semis>=commas?';':',';
  List<List<String>> rows=new ArrayList<>();List<String> row=new ArrayList<>();StringBuilder f=new StringBuilder();boolean q=false;
  for(int i=0;i<s.length();i++){char ch=s.charAt(i);if(q){if(ch=='"'){if(i+1<s.length()&&s.charAt(i+1)=='"'){f.append('"');i++;}else q=false;}else f.append(ch);continue;}
   if(ch=='"')q=true;else if(ch==sep){row.add(f.toString());f.setLength(0);}else if(ch=='\n'||ch=='\r'){if(ch=='\r'&&i+1<s.length()&&s.charAt(i+1)=='\n')i++;row.add(f.toString());rows.add(row);row=new ArrayList<>();f.setLength(0);}else f.append(ch);}
  if(f.length()>0||!row.isEmpty()){row.add(f.toString());rows.add(row);}
  List<List<String>> out=new ArrayList<>();for(List<String> r:rows){boolean any=false;for(String v:r)if(!v.trim().isEmpty())any=true;if(any)out.add(r);}return out;
 }
 /** Lê um backup .json da Caverna dos CLTs ou a planilha .csv exportada por ele. */
 static JSONArray parse(String text,String name)throws IOException{
  String t=text==null?"":text.trim();if(t.startsWith("\uFEFF"))t=t.substring(1);JSONArray src=new JSONArray();
  try{
   if(name.toLowerCase(Locale.ROOT).endsWith(".json")||t.startsWith("{")||t.startsWith("[")){Object v=new JSONTokener(t).nextValue();if(v instanceof JSONArray)src=(JSONArray)v;else if(v instanceof JSONObject&&((JSONObject)v).optJSONArray("items")!=null)src=((JSONObject)v).optJSONArray("items");else throw new IOException("Este arquivo não é um backup da Caverna dos CLTs.");}
   else{List<List<String>> rows=parseCsv(t);if(rows.size()<2)throw new IOException("A planilha está vazia.");Map<String,String> byHeader=new HashMap<>();for(int i=0;i<FIELDS.length;i++){byHeader.put(norm(HEADERS[i]),FIELDS[i]);byHeader.put(FIELDS[i],FIELDS[i]);}
    List<String> keys=new ArrayList<>();for(String h:rows.get(0)){String k=byHeader.get(norm(h));keys.add(k==null?"":k);}if(!keys.contains("nome")||!keys.contains("categoria"))throw new IOException("A planilha precisa das colunas Categoria e Nome.");
    for(int r=1;r<rows.size();r++){JSONObject o=new JSONObject();List<String> row=rows.get(r);for(int i=0;i<keys.size()&&i<row.size();i++)if(!keys.get(i).isEmpty()&&!row.get(i).isEmpty())o.put(keys.get(i),row.get(i));src.put(o);}}
  }catch(JSONException e){throw new IOException("Este arquivo não é um backup válido.");}
  JSONArray out=new JSONArray();
  for(int i=0;i<src.length();i++){JSONObject it=src.optJSONObject(i);if(it==null)continue;JSONObject o=new JSONObject();
   try{for(String f:FIELDS){Object v=it.opt(f);if(v==null||v==JSONObject.NULL||"".equals(v))continue;
     if(f.equals("generos")){JSONArray g=new JSONArray();if(v instanceof JSONArray){JSONArray a=(JSONArray)v;for(int k=0;k<a.length();k++)g.put(a.optString(k));}else for(String p:String.valueOf(v).split("\\s*[•,|]\\s*"))if(!p.isEmpty())g.put(p);o.put(f,g);}
     else if(f.equals("capa_adulta"))o.put(f,Boolean.TRUE.equals(v)||String.valueOf(v).matches("(?i)true|sim|1"));
     else if(NUMERIC.contains(f))o.put(f,String.valueOf(v).replace(',','.').trim());
     else o.put(f,String.valueOf(v));}
    String cat=norm(o.optString("categoria"));if(cat.startsWith("jogo"))o.put("categoria","jogos");else if(cat.startsWith("filme")||cat.startsWith("serie")||cat.startsWith("anime"))o.put("categoria","filmes");
    if(!o.optString("nome").trim().isEmpty()&&("jogos".equals(o.optString("categoria"))||"filmes".equals(o.optString("categoria"))))out.put(o);}catch(JSONException ignored){}}
  return out;
 }

 // ——— Interface ———
 static void addTo(Context c,LinearLayout panel){
  TextView title=NativeSheet.text(c,"Backup da coleção",18,0xfff3eafa);title.setTypeface(null,android.graphics.Typeface.BOLD);title.setPadding(0,NativeSheet.dp(c,18),0,0);panel.addView(title);
  panel.addView(NativeSheet.text(c,"Baixe todos os seus jogos, filmes, séries e animes, com status, notas, datas, horas e reviews.",13,0xffb7aec6));
  Button csv=button(c,"Exportar planilha (.csv)"),json=button(c,"Exportar backup completo (.json)"),restore=button(c,"Restaurar backup…");panel.addView(csv);panel.addView(json);panel.addView(restore);
  panel.addView(NativeSheet.text(c,"A restauração só adiciona o que estiver faltando: nada é apagado nem sobrescrito, e não gera XP nem avisos no feed.",12,0xff9ca9b8));
  TextView status=NativeSheet.text(c,"",13,0xffe9e4f2);panel.addView(status);
  if(!(c instanceof MainActivity)){csv.setEnabled(false);json.setEnabled(false);restore.setEnabled(false);status.setText("Abra pelo menu principal para usar o backup.");return;}
  MainActivity a=(MainActivity)c;Button[] all={csv,json,restore};
  csv.setOnClickListener(v->export(a,false,status,all));json.setOnClickListener(v->export(a,true,status,all));restore.setOnClickListener(v->a.chooseBackupFile(uri->restore(a,uri,status,all)));
 }
 private static Button button(Context c,String label){Button b=new Button(c);b.setText(label);AppStyle.button(b,false);return b;}
 private static void enable(Button[] all,boolean on){for(Button b:all)b.setEnabled(on);}
 private static void export(MainActivity a,boolean json,TextView status,Button[] all){
  String stamp=new java.text.SimpleDateFormat("yyyyMMdd-HHmmss",Locale.ROOT).format(new Date());
  a.chooseBackupDestination(json?"application/json":"text/csv","Caverna-dos-CLTs-Colecao-"+stamp+(json?".json":".csv"),uri->{enable(all,false);status.setText("Preparando sua coleção…");
   new AccountRepository(a).exportLibrary((rows,error)->{if(error!=null){enable(all,true);status.setText(error);return;}
    new Thread(()->{String msg;try{String iso=new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ",Locale.ROOT).format(new Date());byte[] body=(json?toJson(rows,iso):"\uFEFF"+toCsv(rows)).getBytes(StandardCharsets.UTF_8);
      try(OutputStream o=a.getContentResolver().openOutputStream(uri)){if(o==null)throw new IOException("sem destino");o.write(body);}msg=rows.length()+" títulos exportados.";}
     catch(Exception e){msg="Não foi possível salvar o arquivo.";}
     final String done=msg;a.runOnUiThread(()->{enable(all,true);status.setText(done);});}).start();});});
 }
 private static void restore(MainActivity a,Uri uri,TextView status,Button[] all){
  enable(all,false);status.setText("Lendo o arquivo…");
  new Thread(()->{JSONArray items=null;String problem=null;
   try(InputStream in=a.getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("Não foi possível abrir o arquivo.");ByteArrayOutputStream buf=new ByteArrayOutputStream();byte[] chunk=new byte[16384];int n;while((n=in.read(chunk))>0){buf.write(chunk,0,n);if(buf.size()>40_000_000)throw new IOException("Arquivo grande demais.");}
    String name=uri.getLastPathSegment()==null?"":uri.getLastPathSegment();items=parse(buf.toString("UTF-8"),name);}
   catch(IOException e){problem=e.getMessage();}
   final JSONArray parsed=items;final String fail=problem;
   a.runOnUiThread(()->{if(fail!=null||parsed==null){enable(all,true);status.setText(fail==null?"Este arquivo não é um backup válido.":fail);return;}
    if(parsed.length()==0){enable(all,true);status.setText("Nenhum título encontrado no arquivo.");return;}
    int games=0;for(int i=0;i<parsed.length();i++)if("jogos".equals(parsed.optJSONObject(i).optString("categoria")))games++;
    new AlertDialog.Builder(a).setTitle("Restaurar "+parsed.length()+" títulos?").setMessage(games+" jogos e "+(parsed.length()-games)+" filmes, séries e animes.\n\nSó entram os que ainda não estão na sua coleção. Nada será apagado ou alterado.")
     .setNegativeButton("Cancelar",(d,w)->{enable(all,true);status.setText("Restauração cancelada.");}).setOnCancelListener(d->{enable(all,true);status.setText("Restauração cancelada.");})
     .setPositiveButton("Restaurar",(d,w)->batch(a,parsed,0,new int[3],status,all)).show();});}).start();
 }
 private static void batch(MainActivity a,JSONArray items,int start,int[] totals,TextView status,Button[] all){
  if(start>=items.length()){enable(all,true);status.setText("Pronto: "+totals[0]+" adicionados, "+totals[1]+" já estavam na coleção"+(totals[2]>0?", "+totals[2]+" com dados inválidos":"")+".");return;}
  int end=Math.min(items.length(),start+500);JSONArray part=new JSONArray();for(int i=start;i<end;i++)part.put(items.opt(i));status.setText("Restaurando… "+end+" de "+items.length());
  new AccountRepository(a).importItems(part,(rows,error)->{if(error!=null){enable(all,true);status.setText(error+" ("+totals[0]+" adicionados antes da falha)");return;}JSONObject r=rows==null?null:rows.optJSONObject(0);if(r!=null){totals[0]+=r.optInt("added");totals[1]+=r.optInt("skipped");totals[2]+=r.optInt("failed");}batch(a,items,end,totals,status,all);});
 }
}
