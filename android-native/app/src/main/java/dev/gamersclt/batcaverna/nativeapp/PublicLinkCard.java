package dev.gamersclt.batcaverna.nativeapp;

import android.app.AlertDialog;
import android.content.Context;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;

/**
 * "Link público da coleção" nas Configurações › Privacidade. Desligado por padrão; ligar gera um
 * link com código aleatório, que pode ser compartilhado, copiado, trocado ou desligado.
 */
final class PublicLinkCard {
 static final String BASE="https://batcavernaclt.gamersclt.workers.dev/c/";
 private PublicLinkCard(){}
 // minSdk 23: sem java.util.function.
 private interface Action{void run(String action,String busy);}

 /** Código válido (32 hex) da resposta da função, ou null. */
 static String token(JSONArray rows){
  if(rows==null||rows.length()==0)return null;String t=rows.optJSONObject(0)==null?"":rows.optJSONObject(0).optString("value","");
  return t.matches("[0-9a-f]{32}")?t:null;
 }
 static String url(String token){return token==null?null:BASE+token;}

 static void addTo(Context c,LinearLayout panel){
  LinearLayout card=SettingsUi.card(c,panel,"Link público");
  Switch toggle=new Switch(c);toggle.setEnabled(false);toggle.setTag("settings-public-link");
  SettingsUi.switchRow(c,card,"🔗","Link público da coleção","Quem tiver o link vê títulos, status, notas, plataformas e horas. Comentários, preços e datas não aparecem, e capas adultas ficam de fora.",toggle);
  LinearLayout share=SettingsUi.row(c,card,"📤","Compartilhar link",null,null,false,null),copy=SettingsUi.row(c,card,"","Copiar link",null,null,false,null),rotate=SettingsUi.row(c,card,"","Trocar link","O link atual para de funcionar e um novo é criado.",null,false,null);
  TextView status=new TextView(c);status.setTextSize(12);status.setTextColor(NativeTheme.muted(c));status.setPadding(NativeSheet.dp(c,14),NativeSheet.dp(c,4),NativeSheet.dp(c,14),NativeSheet.dp(c,10));status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);card.addView(status);
  share.setTag("settings-public-link-share");copy.setTag("settings-public-link-copy");rotate.setTag("settings-public-link-rotate");
  String[] current={null};boolean[] painting={false};AccountRepository repo=new AccountRepository(c);
  Runnable paint=()->{boolean on=current[0]!=null;painting[0]=true;toggle.setChecked(on);painting[0]=false;int v=on?View.VISIBLE:View.GONE;share.setVisibility(v);copy.setVisibility(v);rotate.setVisibility(v);};
  Action run=(action,busy)->{toggle.setEnabled(false);status.setText(busy);repo.publicLibrary(action,(rows,error)->{toggle.setEnabled(true);if(error!=null){status.setText(error);paint.run();return;}current[0]=token(rows);paint.run();
    status.setText("get".equals(action)?"":"disable".equals(action)?"Link desligado. Quem tinha o link não vê mais a coleção.":"rotate".equals(action)?"Link trocado. O anterior parou de funcionar.":"Link ligado. Toque em Compartilhar para enviar.");status.setVisibility(status.getText().length()==0?View.GONE:View.VISIBLE);});};
  toggle.setOnCheckedChangeListener((b,on)->{if(painting[0])return;if(on){run.run("enable","Ligando…");return;}
   painting[0]=true;toggle.setChecked(true);painting[0]=false;
   new AlertDialog.Builder(c).setTitle("Desligar o link público?").setMessage("Quem tiver o link deixa de ver sua coleção.").setNegativeButton("Cancelar",null).setPositiveButton("Desligar",(d,w)->run.run("disable","Desligando…")).show();});
  share.setOnClickListener(v->{if(current[0]==null)return;android.content.Intent send=new android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT,"Minha coleção na Caverna dos CLTs: "+url(current[0]));c.startActivity(android.content.Intent.createChooser(send,"Compartilhar coleção"));});
  copy.setOnClickListener(v->{if(current[0]==null)return;android.content.ClipboardManager clip=(android.content.ClipboardManager)c.getSystemService(Context.CLIPBOARD_SERVICE);if(clip!=null){clip.setPrimaryClip(android.content.ClipData.newPlainText("Link da coleção",url(current[0])));Toast.makeText(c,"Link copiado",Toast.LENGTH_SHORT).show();}});
  rotate.setOnClickListener(v->new AlertDialog.Builder(c).setTitle("Trocar o link?").setMessage("O link atual para de funcionar e um novo é criado.").setNegativeButton("Cancelar",null).setPositiveButton("Trocar",(d,w)->run.run("rotate","Trocando…")).show());
  paint.run();status.setVisibility(View.GONE);run.run("get","Carregando…");
 }
}
