package cn.moss.read;
class Pages{
 static int cut(String text,int from){
 int limit=Math.min(text.length(),from+125),fallback=-1;
 for(int i=from;i<limit;i++){
 char ch=text.charAt(i);
 if("。！？!?；\n".indexOf(ch)>=0||ch=='.'&&i+1<text.length()&&Character.isWhitespace(text.charAt(i+1))){
 if(i-from>=52)return i+1;
 fallback=i+1;
 }else if(i-from>=65&&"，,、；; ".indexOf(ch)>=0)fallback=i+1;
 }
 if(limit==text.length())return limit;
 if(fallback>=from+25)return fallback;
 return Character.isHighSurrogate(text.charAt(limit-1))?limit-1:limit;
 }
 static int paragraph(String body,int offset){
 int at=Math.max(0,Math.min(body.length(),offset));
 while(at>0&&body.charAt(at-1)=='\n')at--;
 return body.lastIndexOf('\n',at-1)+1;
 }
 static int boundary(float delta,int origin,int bottom,int threshold,int chapter,int total){
 if(delta>threshold&&origin<=1&&chapter>0)return -1;
 if(delta< -threshold&&origin>=bottom-1&&chapter+1<total)return 1;
 return 0;
 }
}
