package cn.moss.read;
import java.io.*;
import java.nio.file.Files;
import java.util.*;
import org.json.*;
final class Narration {
 static final int LIMIT=10;
 static final class Queue extends ArrayDeque<Part>{
 boolean hasRoom(boolean standby){return size()+(standby?1:0)<LIMIT;}
 int playable(boolean standby){
 int count=standby?1:0;
 for(Part p:this){if(p.file==null)break;count++;}
 return count;
 }
 Part available(){
 for(Part p:this)if(p.file==null&&p.request==null)return p;
 return null;
 }
 void discard(){
 for(Part p:this){if(p.request!=null)p.request.cancel();if(p.file!=null)p.file.delete();}
 clear();
 }
 }
 static final class Cue {
 final int ms,left,right;
 Cue(int ms,int l,int r){this.ms=ms;left=l;right=r;}
 }
 static class Timing{
 final ArrayList<Cue> cues=new ArrayList<>();
 String source; int cursor;
 void reset(String text){source=text.replaceAll("[\\p{Cc}]"," ");cursor=0;cues.clear();}
 void accept(String message){
 try{
 JSONArray entries=new JSONObject(message.substring(message.indexOf('{'))).getJSONArray("Metadata");
 for(int i=0;i<entries.length();i++){
 JSONObject entry=entries.getJSONObject(i);
 if(!"SentenceBoundary".equals(entry.optString("Type")))continue;
 JSONObject data=entry.getJSONObject("Data");
 String sentence=data.getJSONObject("text").getString("Text").trim();
 if(sentence.isEmpty())continue;
 int at=source.indexOf(sentence,cursor);
 if(at<0)continue;
 cursor=at+sentence.length();
 cues.add(new Cue((int)(data.getLong("Offset")/10000),at,cursor));
 }
 }catch(Exception ignored){}
 }
 void complete(int duration){
 if(!cues.isEmpty()&&source.substring(0,cues.get(0).left).trim().isEmpty()&&source.substring(cursor).trim().isEmpty())return;
 cues.clear();
 for(int i=0;i<source.length();){
 if(Character.isWhitespace(source.charAt(i))){i++;continue;}
 int l=i;
 while(i<source.length()){
 char c=source.charAt(i++);
 if("。！？!?；".indexOf(c)>=0||c=='.'&&(i==source.length()||source.charAt(i)==' '))break;
 }
 cues.add(new Cue((int)((long)duration*l/source.length()),l,i));
 }
 }
 }
 static final class Part{
 final int chapter,offset;final String text;
 File file;Timing timing;Edge request;
 Part(int c,int o,String t){chapter=c;offset=o;text=t;}
 }
 static Part read(File folder,int count,int chapter,int offset)throws IOException{
 for(;chapter<count;chapter++,offset=0){
 String text=new String(Files.readAllBytes(new File(folder,chapter+".txt").toPath()),"UTF-8");
 while(offset<text.length()&&Character.isWhitespace(text.charAt(offset)))offset++;
 if(offset<text.length())return new Part(chapter,offset,text.substring(offset,Pages.cut(text,offset)));
 }
 return null;
 }
}
