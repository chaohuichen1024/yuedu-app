package cn.moss.read;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.nio.file.*;
import java.util.regex.*;
import javax.xml.parsers.*;
import org.w3c.dom.*;
class Book {
 File dir;
 List<String> titles=new ArrayList<>();
 StringBuilder page=new StringBuilder();
 String title="开篇";
 Book(File d){dir=d;}
 void flush()throws Exception{
 if(page.length()==0)return;
 Files.write(new File(dir,titles.size()+".txt").toPath(),page.toString().getBytes("UTF-8"));
 titles.add(title);page.setLength(0);
 }
 void line(String s)throws Exception{
 s=s.trim();if(s.isEmpty())return;
 if(s.length()<70&&s.matches("^(第[零〇一二三四五六七八九十百千万两0-9０-９]+[章节卷回部篇].*|序章|尾声|后记|(?i:chapter) +[0-9]+.*)$")){flush();title=s;}
 for(int i=0;i<s.length();i+=4000){
 if(page.length()>9000){flush();title=title.replaceAll(" · 续$","")+" · 续";}
 page.append("　　").append(s,i,Math.min(i+4000,s.length())).append("\n\n");
 }
 }
 void txt(File f)throws Exception{
 byte[] sample=new byte[8192];int n;
 try(InputStream in=new FileInputStream(f)){n=in.read(sample);}
 if(n<=0)throw new IOException();
 String enc=new String(sample,0,n,"UTF-8").split("�",-1).length>2?"GB18030":"UTF-8";
 try(BufferedReader r=new BufferedReader(new InputStreamReader(new FileInputStream(f),enc))){
 String s;while((s=r.readLine())!=null)line(s.replace("\ufeff",""));}
 flush();
 }
 long total;
 byte[] entry(ZipFile z,String name)throws Exception{
 ZipEntry e=z.getEntry(name);if(e==null)throw new IOException();
 try(InputStream in=z.getInputStream(e)){
 ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;
 while((n=in.read(b))!=-1){total+=n;if(total>64000000||out.size()+n>4000000)throw new IOException();out.write(b,0,n);}return out.toByteArray();}
 }
 NodeList nodes(Document d,String tag){return d.getElementsByTagNameNS("*",tag);}
 Document xml(byte[] data)throws Exception{
 DocumentBuilderFactory f=DocumentBuilderFactory.newInstance();f.setNamespaceAware(true);
 String s=new String(data,"UTF-8");if(s.contains("<!DOCTYPE")||s.contains("<!ENTITY"))throw new IOException();
 return f.newDocumentBuilder().parse(new org.xml.sax.InputSource(new StringReader(s)));
 }
 void extractCover(ZipFile z,Document d,String op)throws Exception{
 String coverId="";NodeList meta=nodes(d,"meta");
 for(int i=0;i<meta.getLength();i++){Element e=(Element)meta.item(i);if("cover".equalsIgnoreCase(e.getAttribute("name")))coverId=e.getAttribute("content");}
 String link="";NodeList items=nodes(d,"item");
 for(int i=0;i<items.getLength();i++){Element item=(Element)items.item(i);if(!item.getAttribute("media-type").matches("image/(jpeg|png|webp)"))continue;
 String href=item.getAttribute("href");if(item.getAttribute("properties").contains("cover-image")||!coverId.isEmpty()&&item.getAttribute("id").equals(coverId)){link=href;break;}
 if(href.toLowerCase(Locale.ROOT).contains("cover"))link=href;}
 if(link.isEmpty())return;
 String name=Paths.get(op).resolveSibling(java.net.URLDecoder.decode(link.replace("+","%2B"),"UTF-8")).normalize().toString().replace((char)92,(char)47);
 ZipEntry image=z.getEntry(name);if(image==null||image.getSize()>4000000)return;
 Files.write(new File(dir,"cover.bin").toPath(),entry(z,name));}
 void epub(File file)throws Exception{
 try(ZipFile z=new ZipFile(file)){
 String op=((Element)nodes(xml(entry(z,"META-INF/container.xml")),"rootfile").item(0)).getAttribute("full-path");
 Document d=xml(entry(z,op));Map<String,String> map=new HashMap<>();
 NodeList items=nodes(d,"item");
 for(int i=0;i<items.getLength();i++){Element e=(Element)items.item(i);map.put(e.getAttribute("id"),e.getAttribute("href"));}
 try{extractCover(z,d,op);}catch(Exception ignored){}
 NodeList refs=nodes(d,"itemref");
 for(int i=0;i<refs.getLength();i++){
 String href=map.get(((Element)refs.item(i)).getAttribute("idref"));
 String path=Paths.get(op).resolveSibling(java.net.URLDecoder.decode(href.replace("+","%2B"),"UTF-8")).normalize().toString().replace('\\','/');
 String html=new String(entry(z,path),"UTF-8").replaceAll("(?is)<(head|style|script)\\b.*?</\\1>","");
 String text=android.text.Html.fromHtml(html,63).toString().replace("￼","").trim();
 if(text.isEmpty())continue;
 title=text.split("\n",2)[0];if(title.length()>40)title="第 "+(i+1)+" 节";
 for(String s:text.split("\n"))line(s);flush();
 }}
 }
}

