package dev.gamersclt.batcaverna.nativeapp;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import org.json.JSONObject;

/** Regras da comunidade: a conta aceita a versão atual antes de usar o app. */
final class RulesGate {
 static final int VERSION=1;
 static final String URL="https://batcavernaclt.gamersclt.workers.dev/regras";
 static final String SUMMARY="Para usar o Social, os comentários, os clubes e as conversas, aceite as regras da comunidade:\n\n"
  +"• Nada de ofensas, assédio, ameaças ou discurso de ódio.\n"
  +"• Nada de nudez, conteúdo sexual ou violento.\n"
  +"• Nada que envolva menores de idade de forma inadequada (tolerância zero).\n"
  +"• Nada de golpes, spam, pirataria ou dados pessoais de outras pessoas.\n\n"
  +"Conteúdo fora das regras pode ser removido e a conta pode ser suspensa. Use Denunciar e Bloquear quando precisar.";
 private static boolean showing;
 private RulesGate(){}

 static String key(String user){return "rules_v"+VERSION+"_"+user;}

 /** Confere uma vez por conta e versão; o aceite fica salvo no servidor e no aparelho. */
 static void check(Activity a){
  String user=SessionPreferences.get(a).getString("user_id","");if(user.isEmpty()||SessionPreferences.get(a).getBoolean(key(user),false))return;
  new AccountRepository(a).rules("status",(rows,error)->{if(error!=null||a.isFinishing())return;JSONObject r=rows==null?null:rows.optJSONObject(0);
   if(r!=null&&r.optBoolean("accepted")){SessionPreferences.get(a).edit().putBoolean(key(user),true).apply();return;}show(a,user);});}

 static void show(Activity a,String user){if(showing)return;showing=true;
  AlertDialog d=new AlertDialog.Builder(a).setTitle("Regras da comunidade").setMessage(SUMMARY).setCancelable(false)
   .setPositiveButton("Li e aceito",null).setNeutralButton("Ler completas",null).setNegativeButton("Sair da conta",(x,w)->{showing=false;if(a instanceof MainActivity)((MainActivity)a).logout();}).create();
  d.setOnShowListener(x->{
   d.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{try{a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(URL)));}catch(Exception ignored){}});
   d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{v.setEnabled(false);new AccountRepository(a).rules("accept",(rows,error)->{
    if(error!=null){v.setEnabled(true);android.widget.Toast.makeText(a,error,android.widget.Toast.LENGTH_LONG).show();return;}
    SessionPreferences.get(a).edit().putBoolean(key(user),true).apply();showing=false;d.dismiss();});});});
  d.show();}
}
