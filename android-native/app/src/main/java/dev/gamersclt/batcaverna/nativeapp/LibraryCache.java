package dev.gamersclt.batcaverna.nativeapp;

import android.content.Context;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Última cópia da biblioteca guardada no aparelho (pasta privada do app, fora do backup), uma por
 * conta. Faz a biblioteca abrir na hora e continuar visível sem internet; some ao sair da conta.
 */
final class LibraryCache {
 private static final ExecutorService IO=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"library-cache");t.setDaemon(true);return t;});
 private LibraryCache(){}

 static final class Snapshot{final JSONArray rows;final long savedAt;Snapshot(JSONArray rows,long savedAt){this.rows=rows;this.savedAt=savedAt;}}
 interface Reader{void loaded(Snapshot snapshot);}

 static File dir(Context c){return new File(c.getApplicationContext().getNoBackupFilesDir(),"library-cache");}
 static File file(Context c,String user){return new File(dir(c),hash(user)+".json");}

 /** Lê a cópia salva da conta em segundo plano e entrega na thread principal (null se não houver). */
 static void read(Context c,String user,Reader reader){
  Context app=c.getApplicationContext();android.os.Handler main=new android.os.Handler(android.os.Looper.getMainLooper());
  IO.execute(()->{Snapshot s=readNow(app,user);main.post(()->reader.loaded(s));});
 }
 static Snapshot readNow(Context c,String user){
  if(user==null||user.isEmpty())return null;File f=file(c,user);if(!f.isFile())return null;
  try{JSONObject o=new JSONObject(readText(f));
   if(!user.equals(o.optString("user")))return null;JSONArray rows=o.optJSONArray("rows");return rows==null?null:new Snapshot(rows,o.optLong("saved_at"));}
  catch(Exception e){f.delete();return null;}
 }
 // minSdk 23: sem java.nio.file.
 private static String readText(File f)throws java.io.IOException{try(java.io.FileInputStream in=new java.io.FileInputStream(f)){java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream((int)Math.max(32,f.length()));byte[] buf=new byte[16384];int n;while((n=in.read(buf))>0)out.write(buf,0,n);return new String(out.toByteArray(),StandardCharsets.UTF_8);}}
 /** Salva a cópia em segundo plano (troca atômica do arquivo, para não deixar cópia pela metade). */
 static void write(Context c,String user,JSONArray rows){
  if(user==null||user.isEmpty()||rows==null)return;Context app=c.getApplicationContext();String text;
  try{text=new JSONObject().put("user",user).put("saved_at",System.currentTimeMillis()).put("rows",rows).toString();}catch(Exception e){return;}
  IO.execute(()->writeNow(app,user,text));
 }
 static void writeNow(Context c,String user,String text){
  File d=dir(c);if(!d.isDirectory()&&!d.mkdirs())return;File target=file(c,user),tmp=new File(d,target.getName()+".tmp");
  try(FileOutputStream out=new FileOutputStream(tmp)){out.write(text.getBytes(StandardCharsets.UTF_8));out.getFD().sync();}catch(Exception e){tmp.delete();return;}
  if(!tmp.renameTo(target))tmp.delete();
 }
 /** Apaga as cópias de todas as contas (ao sair da conta ou excluir a conta). */
 static void clear(Context c){Context app=c.getApplicationContext();IO.execute(()->clearNow(app));}
 static void clearNow(Context c){File d=dir(c);File[] files=d.listFiles();if(files!=null)for(File f:files)f.delete();}

 /** "hoje às 14:05", "ontem às 09:10" ou "12/12 às 18:30". */
 static String when(long savedAt,long now){
  java.util.Calendar saved=java.util.Calendar.getInstance(),today=java.util.Calendar.getInstance();saved.setTimeInMillis(savedAt);today.setTimeInMillis(now);
  String time=String.format(java.util.Locale.ROOT,"%02d:%02d",saved.get(java.util.Calendar.HOUR_OF_DAY),saved.get(java.util.Calendar.MINUTE));
  int days=(int)Math.round((startOfDay(today)-startOfDay(saved))/86_400_000.0);
  if(days<=0)return "hoje às "+time;if(days==1)return "ontem às "+time;
  return String.format(java.util.Locale.ROOT,I18n.english()?"%02d/%02d at %s":"%02d/%02d às %s",saved.get(java.util.Calendar.DAY_OF_MONTH),saved.get(java.util.Calendar.MONTH)+1,time);
 }
 private static long startOfDay(java.util.Calendar c){java.util.Calendar d=(java.util.Calendar)c.clone();d.set(java.util.Calendar.HOUR_OF_DAY,12);d.set(java.util.Calendar.MINUTE,0);d.set(java.util.Calendar.SECOND,0);d.set(java.util.Calendar.MILLISECOND,0);return d.getTimeInMillis();}
 private static String hash(String user){
  try{byte[] d=MessageDigest.getInstance("SHA-256").digest(user.getBytes(StandardCharsets.UTF_8));StringBuilder b=new StringBuilder();for(int i=0;i<16;i++)b.append(String.format(java.util.Locale.ROOT,"%02x",d[i]));return b.toString();}
  catch(Exception e){return Integer.toHexString(user.hashCode());}
 }
}
