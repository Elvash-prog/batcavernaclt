package dev.gamersclt.batcaverna.nativeapp;
import java.net.URI;
final class UpdatePolicy {
 /** Tags 1.x anteriores a esta data são da numeração antiga e ficam abaixo da linha oficial. */
 static final String OFFICIAL_SINCE="2026-12-20";
 static long version(String name){try{String[] parts=name.split("\\.");if(parts.length!=3)return -1;long n=0;for(String part:parts){int v=Integer.parseInt(part);if(v<0||v>1000000)return -1;n=(n<<20)+v;}return n;}catch(RuntimeException e){return -1;}}
 static long rank(String name,String published){
  long v=version(name);if(v<0)return v;
  if(name.startsWith("1.")&&published!=null&&published.compareTo(OFFICIAL_SINCE)>=0)v|=1L<<62;
  return v;
 }
 static long rank(String tag,String published,boolean android){
  if(!tag.matches("android-v[0-9]+\\.[0-9]+\\.[0-9]+"))return -1;
  return rank(tag.substring(9),published);
 }
 /** A versão instalada é da linha oficial a partir do versionCode 183 (1.0.0). */
 static long installed(String name,int code){return rank(name,code>=183?OFFICIAL_SINCE:"");}
 static void validateUrl(String value){
  URI uri=URI.create(value);
  if(!"https".equals(uri.getScheme())||!"github.com".equals(uri.getHost())||uri.getUserInfo()!=null||uri.getPort()!=-1||uri.getRawQuery()!=null||uri.getRawFragment()!=null||!uri.getRawPath().startsWith("/Elvash-prog/batcavernaclt/releases/download/android-v")||uri.getRawPath().contains("..")||uri.getRawPath().contains("%"))throw new IllegalArgumentException("Endereço de atualização inválido.");
 }
}
