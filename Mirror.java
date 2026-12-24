package cn.moss.read;
import java.net.*;
import java.util.*;
import java.io.*;
final class Mirror {
 static boolean valid(String h){
 return h!=null&&h.length()<=253&&h.matches("([a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?[.])+[a-z]{2,63}")&&!h.matches(".*[.](localhost|local|internal|lan|invalid|test|home|onion)");
 }
 static String target(String value)throws Exception{
 URI u=new URI(value);
 String h=u.getHost();
 if(h==null||!"https".equalsIgnoreCase(u.getScheme())||u.getRawUserInfo()!=null||u.getPort()!=-1&&u.getPort()!=443)throw new IOException();
 h=h.toLowerCase(Locale.ROOT);
 if(!valid(h))throw new IOException();
 return h;
 }
 static boolean redirect(int code){return code==301||code==302||code==303||code==307||code==308;}
 static URL next(URL old,String loc)throws Exception{
 if(loc==null||loc.trim().isEmpty())throw new IOException();
 URL u=new URL(old,loc);target(u.toExternalForm());return u;
 }
 static void checkPublic(String h)throws Exception{
 for(InetAddress a:InetAddress.getAllByName(h)){
 if(a.isLoopbackAddress()||a.isAnyLocalAddress()||a.isLinkLocalAddress()||a.isSiteLocalAddress()||a.isMulticastAddress()||(a instanceof Inet6Address&&(a.getAddress()[0]&254)==252))throw new IOException();
 }
 }
 static String resolve(String entry)throws Exception{
 URL u=new URL("https://"+entry+"/");Set<String> seen=new HashSet<>();
 for(int i=0;i<=6;i++){
 if(!seen.add(u.toString()))throw new IOException();
 String h=target(u.toString());checkPublic(h);
 HttpURLConnection c=Catalog.open(u);
 try{
 c.setConnectTimeout(6500);c.setReadTimeout(9000);
 c.setRequestProperty("User-Agent","Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36");
 int code=c.getResponseCode();
 if(!redirect(code))return h;
 u=next(u,c.getHeaderField("Location"));
 }finally{c.disconnect();}
 }
 throw new IOException("跳转次数过多");
 }

 static final String ENTRY="zlib.re";
 static String find()throws Exception{
 String h;try{h=resolve(ENTRY);}catch(SocketTimeoutException timeout){h=resolve(ENTRY);}
 Catalog check=new Catalog();check.host=h;check.measure();return h;
 }
}