package cn.moss.read;
import java.net.*;
import org.json.*;
class MirrorTest{
 public static void main(String[] args)throws Exception{
 URL u=new URL("https://"+Mirror.ENTRY+"/");
 URL a=Mirror.next(u,"//new.example.org/path/");a=Mirror.next(a,"../next");
 if(!a.toString().equals("https://new.example.org/next"))throw new AssertionError();
 Catalog api=new Catalog();api.host=Mirror.find();
 System.out.println(u+" -> "+api.host);
 JSONArray one=api.browse("",1,true,16),two=api.browse("",2,true,16),search=api.browse("历史",1,true,16);
 JSONObject b=one.getJSONObject(0);
 if(!api.detail(b).getString("id").equals(b.getString("id"))||search.length()==0||two.length()==0)throw new AssertionError();
 System.out.println("pages "+one.length()+","+two.length()+" search "+search.length()+" detail "+b.getString("id"));
 URL image=new URL(b.getString("cover"));Mirror.checkPublic(Mirror.target(image.toString()));
 HttpURLConnection c=Catalog.open(image);System.out.println("cover "+c.getResponseCode()+" "+c.getContentType());c.disconnect();
 System.out.println("popular "+api.popular().length());
 }
}
