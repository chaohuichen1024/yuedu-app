package cn.moss.read;
import java.io.*;
import java.net.*;
import java.util.*;
import java.security.*;
import javax.net.ssl.*;
import static java.nio.charset.StandardCharsets.UTF_8;

class Edge {
 static final String HOST="speech.platform.bing.com", CLIENT="6A5AA1D4EAFF4E9FB37E23D68491D6F4";
 static final SecureRandom rng=new SecureRandom();
 static String id(){return UUID.randomUUID().toString().replace("-","");}
 static String b64(byte[] data){return Base64.getEncoder().encodeToString(data);}
 static String gec()throws Exception{
 long ticks=(System.currentTimeMillis()/1000+11644473600L)/300*3000000000L;
 return io.github.whitemagic2014.tts.EdgeGec.generateToken(ticks);
 }
 static void send(OutputStream out,int op,byte[] bytes)throws IOException{
 int n=bytes.length;out.write(128|op);
 if(n<126)out.write(128|n);else{out.write(254);out.write(n>>8);out.write(n);}
 byte[] mask=new byte[4];rng.nextBytes(mask);out.write(mask);
 for(int i=0;i<n;i++)bytes[i]^=mask[i%4];
 out.write(bytes);out.flush();
 }
 final Narration.Timing timing=new Narration.Timing();
 void receive(DataInputStream in,OutputStream out,OutputStream audio)throws Exception{
 ByteArrayOutputStream buf=new ByteArrayOutputStream();int type=0,total=0;
 for(int i=0;i<4096;i++){
 int first=in.readUnsignedByte(),op=first&15,n=in.readUnsignedByte();
 if(n>127||op==8)throw new IOException("closed");
 long len=n==126?in.readUnsignedShort():n==127?in.readLong():n;
 if(len<0||len>1048576||buf.size()+len>1048576)throw new IOException();
 byte[] data=new byte[(int)len];in.readFully(data);
 if(op>=8){if(op==9)send(out,10,data);continue;}
 if(op!=0)type=op;
 buf.write(data);if(first<128)continue;
 data=buf.toByteArray();buf.reset();
 if(type==1){String msg=new String(data,UTF_8);if(msg.contains("Path:audio.metadata"))timing.accept(msg);}
 if(type==1&&new String(data,UTF_8).contains("Path:turn.end")){
 if(total==0)throw new IOException("no audio");return;}
 if(type==2&&data.length>=2){
 int h=(data[0]&255)*256+(data[1]&255);
 if(h+2>data.length)throw new IOException();
 if(new String(data,2,h,UTF_8).contains("Path:audio")){
 total+=data.length-h-2;if(total>4000000)throw new IOException();
 audio.write(data,h+2,data.length-h-2);}
 }
 }throw new IOException();
 }
 volatile boolean cancelled;
 volatile Socket socket;
 void cancel(){cancelled=true;Socket s=socket;if(s!=null)new Thread(()->{try{s.close();}catch(Exception ignored){}}).start();}
 void synthesize(String voice,String part,File tmp)throws Exception{
 for(int n=0;n<3;n++){
 if(cancelled||Thread.currentThread().isInterrupted())throw new InterruptedIOException();
 try{speak(voice,part,tmp);return;}
 catch(IOException e){if(n==2||cancelled)throw e;Thread.sleep(400L*(n+1));}
 }
 }
 void speak(String voice,String text,File file)throws Exception{
 timing.reset(text);
 try(Socket raw=new Socket()){
 socket=raw;if(cancelled)throw new InterruptedIOException();
 raw.connect(new InetSocketAddress(HOST,443),10000);raw.setSoTimeout(18000);
 try(SSLSocket tls=(SSLSocket)((SSLSocketFactory)SSLSocketFactory.getDefault()).createSocket(raw,HOST,443,true)){
 SSLParameters params=tls.getSSLParameters();params.setEndpointIdentificationAlgorithm("HTTPS");tls.setSSLParameters(params);tls.startHandshake();
 DataInputStream in=new DataInputStream(new BufferedInputStream(tls.getInputStream()));
 OutputStream out=new BufferedOutputStream(tls.getOutputStream());
 byte[] nonce=new byte[16];rng.nextBytes(nonce);String key=b64(nonce);
 String path="/consumer/speech/synthesize/readaloud/edge/v1?TrustedClientToken="+CLIENT+"&ConnectionId="+id()+"&Sec-MS-GEC="+gec()+"&Sec-MS-GEC-Version=2-143.0.3650.75";
 String request="GET "+path+" HTTP/1.1\r\nHost: "+HOST+"\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Key: "+key+"\r\nSec-WebSocket-Version: 13\r\nOrigin: chrome-extension://jdiccldimpdaibmpdkjnbmckianbfold\r\nUser-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Safari/537.36 Edg/143.0.0.0\r\nCookie: muid="+id().toUpperCase(Locale.US)+";\r\n\r\n";
 out.write(request.getBytes(UTF_8));out.flush();
 StringBuilder header=new StringBuilder();
 while(header.length()<16384){header.append((char)in.readUnsignedByte());if(header.length()>=4&&header.substring(header.length()-4).equals("\r\n\r\n"))break;}
 String accept=b64(MessageDigest.getInstance("SHA-1").digest((key+"258EAFA5-E914-47DA-95CA-C5AB0DC85B11").getBytes(UTF_8)));
 if(!header.toString().startsWith("HTTP/1.1 101 ")||header.indexOf(accept)<0)throw new IOException(header.toString().split("\r")[0]);
 java.text.SimpleDateFormat fmt=new java.text.SimpleDateFormat("EEE MMM dd yyyy HH:mm:ss 'GMT+0000 (Coordinated Universal Time)'",Locale.US);
 fmt.setTimeZone(TimeZone.getTimeZone("UTC"));String stamp=fmt.format(new Date());
 send(out,1,("X-Timestamp:"+stamp+"\r\nContent-Type:application/json; charset=utf-8\r\nPath:speech.config\r\n\r\n{\"context\":{\"synthesis\":{\"audio\":{\"metadataoptions\":{\"sentenceBoundaryEnabled\":\"true\",\"wordBoundaryEnabled\":\"false\"},\"outputFormat\":\"audio-24khz-48kbitrate-mono-mp3\"}}}}\r\n").getBytes(UTF_8));
 String lang=voice.substring(0,5);
 String safe=text.replaceAll("[\\p{Cc}]", " ").replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
 String xml="<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='"+lang+"'><voice name='Microsoft Server Speech Text to Speech Voice ("+lang+", "+voice.substring(6)+")'><prosody pitch='+0Hz' rate='-5%' volume='+0%'>"+safe+"</prosody></voice></speak>";
 send(out,1,("X-RequestId:"+id()+"\r\nContent-Type:application/ssml+xml\r\nX-Timestamp:"+stamp+"Z\r\nPath:ssml\r\n\r\n"+xml).getBytes(UTF_8));
 try(OutputStream audio=new BufferedOutputStream(new FileOutputStream(file))){receive(in,out,audio);}
 }}
 }
 public static void main(String[] args)throws Exception{new Edge().speak(args[0],"你好，欢迎使用青简。",new File("sample.mp3"));}
}



