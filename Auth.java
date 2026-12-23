package cn.moss.read;
import java.io.*;
import java.net.*;
import java.util.*;
import org.json.*;

final class Auth {
 static class Problem extends IOException{
 final String type;
 Problem(String type,String text){super(text);this.type=type;}
 }
 static boolean needsLogin(String s){
 String v=s.toLowerCase(Locale.ROOT);
 return v.contains("please login")||v.contains("log in")||v.contains("sign in")||v.contains("登录")||v.contains("登入")||v.contains("登錄")||v.contains("unauthorized");
 }
 static Problem reason(String message,int code){
 String m=message.toLowerCase(Locale.ROOT);
 if(code==429||m.contains("too many")||m.contains("频繁"))return new Problem("LIMIT","请求过于频繁，请稍后再试");
 if(m.contains("captcha")||m.contains("验证码")||m.contains("verification")||m.contains("two-factor"))return new Problem("VERIFY","书站要求额外验证，请先在书站完成验证");
 if(m.contains("incorrect email")||m.contains("wrong password")||m.contains("密码错误")||m.contains("密碼錯誤")||m.contains("invalid password"))return new Problem("PASSWORD","书站提示邮箱或密码错误，请核对后再试");
 if(m.contains("authorization failed")||m.contains("授权失败")||m.contains("授權失敗")||m.contains("认证失败"))return new Problem("AUTH","书站未向此登录接口签发会话");
 if(m.contains("quota")||m.contains("download limit")||m.contains("下载限制")||m.contains("下载次数")||m.contains("下载上限"))return new Problem("QUOTA","书站下载额度已用完，请等待额度恢复");
 if(code>=500)return new Problem("SERVER","书站暂不可用，请稍后重试");
 if(code>=300&&code<400)return new Problem("REDIRECT","书站要求网页跳转，未转发登录信息");
 if(needsLogin(message))return new Problem("SESSION","书站要求重新登录");
 return new Problem("REJECTED","书站未接受此次请求");
 }
 static String readCookie(HttpURLConnection c,JSONObject o)throws Exception{
 Map<String,String> pairs=new HashMap<>();
 if(c.getHeaderFields()!=null)for(Map.Entry<String,List<String>> h:c.getHeaderFields().entrySet()){
 if(!"Set-Cookie".equalsIgnoreCase(h.getKey()))continue;
 for(String v:h.getValue())add(pairs,v);
 }
 if(pairs.size()<2)for(int i=1;i<100&&c.getHeaderFieldKey(i)!=null;i++)if("Set-Cookie".equalsIgnoreCase(c.getHeaderFieldKey(i)))add(pairs,c.getHeaderField(i));
 String uid=pairs.get("remix_userid"),key=pairs.get("remix_userkey");
 JSONObject user=o.optJSONObject("user");
 if(user!=null){if(uid==null)uid=Catalog.value(user,"id");if(key==null)key=Catalog.value(user,"remix_userkey");if(key.isEmpty())key=Catalog.value(user,"remix_user_key");}
 if(uid==null||key==null||!uid.matches("[1-9][0-9]*")||!key.matches("[a-zA-Z0-9._-]{1,1024}"))throw new Problem("NO_SESSION","未收到有效会话，无法保持登录");
 return "remix_userid="+uid+"; remix_userkey="+key;
 }
 static void add(Map<String,String> map,String line){
 if(line==null)return;String[] parts=line.split(";",2)[0].trim().split("=",2);
 if(parts.length==2&&(parts[0].equals("remix_userid")||parts[0].equals("remix_userkey"))&&!parts[1].isEmpty())map.put(parts[0],parts[1]);
 }
}

