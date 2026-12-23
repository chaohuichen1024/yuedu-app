package cn.moss.read;
import java.io.*;
import java.net.*;
import java.util.*;
import java.nio.file.*;
import org.json.*;
class Catalog{
 static final String[] hosts={"zh.can101.ru"};
 volatile String host=hosts[0];
 volatile String cookie="";
 volatile String accountHost="";
 
 
 static final String sample="message=&languages%5B%5D=chinese&limit=1&extensions%5B%5D=epub";
 String measure()throws Exception{
 long start=System.nanoTime();
 path(api("/eapi/book/search",sample,false).getJSONArray("books").getJSONObject(0));
 return host+"\n书目连接正常   ·   "+(System.nanoTime()-start)/1000000+" ms";
 }
 String[] candidates(){return hosts;} static class Login extends IOException{}
 static String enc(String s)throws Exception{return URLEncoder.encode(s,"UTF-8");}
 static String value(JSONObject o,String key){return o.isNull(key)?"":o.optString(key,"");}
 static String path(JSONObject b)throws Exception{
 String id=value(b,"id"),hash=b.getString("hash");
 if(!id.matches("[0-9]+")||!hash.matches("[a-zA-Z0-9]+"))throw new IOException();
 return "/eapi/book/"+id+"/"+hash;
 }
 static HttpURLConnection open(URL url)throws Exception{
 if(!"https".equals(url.getProtocol())||url.getUserInfo()!=null||url.getPort()!=-1&&url.getPort()!=443)throw new IOException();
 HttpURLConnection c=(HttpURLConnection)url.openConnection();c.setConnectTimeout(10000);c.setReadTimeout(20000);c.setInstanceFollowRedirects(false);c.setUseCaches(false);return c;
 }
 JSONObject api(String path,String form,boolean auth)throws Exception{
 String origin=auth&&!cookie.isEmpty()?accountHost:host;
 HttpURLConnection c=open(new URL("https://"+origin+path));
 try{
 c.setRequestProperty("source","android");c.setRequestProperty("Accept-Encoding","identity");c.setRequestProperty("User-Agent","QingJian/1.0 (Android)");if(!auth&&path.indexOf("login")<0){c.setConnectTimeout(4500);c.setReadTimeout(8000);}c.setRequestProperty("Accept","application/json");
 if(auth&&!cookie.isEmpty()){
 c.setRequestProperty("Cookie",cookie);
 for(String pair:cookie.split("; ")){String[] kv=pair.split("=",2);if(kv.length==2&&kv[0].matches("remix_user(id|key)"))c.setRequestProperty(kv[0].replace("_","-"),kv[1]);}
 }
 if(form!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type","application/x-www-form-urlencoded");byte[] payload=form.getBytes("UTF-8");c.setFixedLengthStreamingMode(payload.length);try(OutputStream out=c.getOutputStream()){out.write(payload);}}
 int code=c.getResponseCode();
 InputStream input=code>=400?c.getErrorStream():c.getInputStream();
 if(input==null)throw Auth.reason("",code);
 ByteArrayOutputStream data=new ByteArrayOutputStream();
 try(InputStream in="gzip".equalsIgnoreCase(c.getContentEncoding())?new java.util.zip.GZIPInputStream(input):input){copy(in,data,6000000);}
 String raw=data.toString("UTF-8").trim();
 if(!raw.startsWith("{"))throw new Auth.Problem("WEB","书站返回网页而非接口数据，HTTP "+code);
 JSONObject o=new JSONObject(raw);
 if(o.optInt("success",0)!=1){
 String err=value(o,"error");

 if(err.isEmpty())err=value(o,"message");
 Auth.Problem reason=Auth.reason(err,code);
 if(auth&&(Auth.needsLogin(err)||code==401||"AUTH".equals(reason.type)))throw new Login();
 throw reason;
 }
 if(path.equals("/eapi/user/login")){
 String saved=Auth.readCookie(c,o);accountHost=origin;cookie=saved;
 }
 return o;
 }finally{c.disconnect();}
 }
 JSONArray search(String term)throws Exception{
 return browse(term,1,false,40);}
 JSONArray browse(String term,int page,boolean chinese,int limit)throws Exception{
 Exception error=null;
 for(String h:candidates()){host=h;
 try{return api("/eapi/book/search","message="+enc(term)+"&page="+page+"&limit="+limit+(chinese?"&languages%5B%5D=chinese":"")+"&extensions%5B%5D=epub&extensions%5B%5D=txt",false).getJSONArray("books");}catch(Exception e){error=e;}}
 throw error;
 }
 JSONArray popular()throws Exception{return requestRead("/eapi/book/most-popular").getJSONArray("books");}
 JSONObject requestRead(String path)throws Exception{
 Exception error=null;for(String h:candidates()){host=h;try{return api(path,null,false);}catch(Exception e){error=e;}}throw error;}
 JSONObject detail(JSONObject b)throws Exception{return requestRead(path(b)).getJSONObject("book");}
 static JSONArray compact(JSONArray a)throws Exception{
 JSONArray out=new JSONArray();for(int i=0;i<a.length();i++){JSONObject src=a.getJSONObject(i),b=new JSONObject();
 for(String k:new String[]{"id","hash","title","author","cover","extension","filesizeString"})b.put(k,value(src,k));
 if(!value(b,"id").isEmpty())out.put(b);}return out;}
 static int append(JSONArray all,JSONArray more){
 Set<String> ids=new HashSet<>();for(int i=0;i<all.length();i++)ids.add(value(all.optJSONObject(i),"id"));
 int n=all.length();for(int i=0;i<more.length();i++){JSONObject b=more.optJSONObject(i);if(ids.add(value(b,"id")))all.put(b);}return all.length()-n;}
 void login(String email,String password)throws Exception{
 api("/eapi/user/login","email="+enc(email)+"&password="+enc(password),false);
 verify();
 }
 void verify()throws Exception{
 try{JSONObject profile=api("/eapi/user/profile",null,true);
 JSONObject u=profile.optJSONObject("user");if(u==null)u=profile.optJSONObject("profile");
 if(u==null||value(u,"id").isEmpty()||!cookie.startsWith("remix_userid="+value(u,"id")+";"))throw new Auth.Problem("PROFILE","账号资料与登录会话不匹配");
 }catch(Exception e){cookie="";accountHost="";throw e;}
 }
 URL link(JSONObject b)throws Exception{
 JSONObject o=api(path(b)+"/file",null,true);
 JSONObject file=o.optJSONObject("file");String url=value(file==null?o:file,"downloadLink");
 if(url.isEmpty())throw new IOException("书站未提供下载地址");
 return new URL(new URL("https://"+(cookie.isEmpty()?host:accountHost)),url);
 }
 static void copy(InputStream in,OutputStream out,int limit)throws Exception{
 byte[] buf=new byte[16384];int sum=0,n;while((n=in.read(buf))!=-1){sum+=n;if(sum>limit||Thread.currentThread().isInterrupted())throw new IOException("文件过大或已取消");out.write(buf,0,n);}
 if(sum==0)throw new IOException("文件为空");
 }
 Book download(URL url,String format,File folder)throws Exception{
 if(!format.equals("epub")&&!format.equals("txt"))throw new IOException("仅支持 EPUB 和 TXT");
 if(!folder.mkdir())throw new IOException("无法创建书籍目录");
 File tmp=new File(folder,"input");boolean ok=false;
 try{
 for(int i=0;i<6;i++){
 HttpURLConnection c=open(url);
 try{
 if(accountHost.equalsIgnoreCase(url.getHost())&&!cookie.isEmpty())c.setRequestProperty("Cookie",cookie);
 int code=c.getResponseCode();
 if(code>=300&&code<400){url=new URL(url,c.getHeaderField("Location"));continue;}
 if(code!=200)throw new IOException("下载失败 HTTP "+code);
 String mime=String.valueOf(c.getContentType()).toLowerCase(Locale.ROOT);
 if(mime.contains("html")||mime.contains("json"))throw new IOException("书站未返回图书文件");
 try(InputStream in=c.getInputStream();OutputStream out=new FileOutputStream(tmp)){copy(in,out,64000000);}
 long n=c.getContentLengthLong();if(n>=0&&c.getContentEncoding()==null&&tmp.length()!=n)throw new IOException("下载不完整");
 break;
 }finally{c.disconnect();}
 }
 Book b=new Book(folder);
 if(format.equals("txt")){
 try(InputStream in=new FileInputStream(tmp)){byte[] sample=new byte[1024];int n=in.read(sample);
 if(n<=0||new String(sample,0,n,"UTF-8").trim().matches("(?is)^(<html|<!doctype|\\{).*"))throw new IOException("不是纯文本");}
 b.txt(tmp);
 }else b.epub(tmp);
 if(b.titles.isEmpty())throw new IOException("没有可读章节");
 Files.write(new File(folder,"index").toPath(),b.titles);ok=true;return b;
 }finally{tmp.delete();if(!ok){File[] files=folder.listFiles();if(files!=null)for(File f:files)f.delete();folder.delete();}}
 }
}







