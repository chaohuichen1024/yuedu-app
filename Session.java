package cn.moss.read;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.util.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import android.security.keystore.*;
import android.content.SharedPreferences;
final class Session {
 static final String alias="qingjian.z.session.v1";
 static SecretKey key()throws Exception{
 KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
 if(ks.containsAlias(alias))return (SecretKey)ks.getKey(alias,null);
 KeyGenerator gen=KeyGenerator.getInstance("AES","AndroidKeyStore");
 gen.init(new KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build());
 return gen.generateKey();
 }
 static String seal(SecretKey key,String host,String cookie)throws Exception{
 Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key);c.updateAAD(host.getBytes(UTF_8));
 return host+"|"+Base64.getEncoder().encodeToString(c.getIV())+"|"+Base64.getEncoder().encodeToString(c.doFinal(cookie.getBytes(UTF_8)));
 }
 static void open(SecretKey key,String blob,Catalog api)throws Exception{
 String[] a=blob.split("[|]",-1);if(a.length!=3||!Arrays.asList(Catalog.hosts).contains(a[0]))throw new java.io.IOException();
 Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,Base64.getDecoder().decode(a[1])));c.updateAAD(a[0].getBytes(UTF_8));
 String cookie=new String(c.doFinal(Base64.getDecoder().decode(a[2])),UTF_8);
 if(!cookie.matches("remix_userid=[0-9]+; remix_userkey=[a-zA-Z0-9._-]+"))throw new java.io.IOException();
 api.accountHost=a[0];api.cookie=cookie;
 }
 static synchronized void save(SharedPreferences p,Catalog api)throws Exception{
 if(!p.edit().putString("session08",seal(key(),api.accountHost,api.cookie)).commit())throw new java.io.IOException();
 }
 static synchronized void restore(SharedPreferences p,Catalog api)throws Exception{
 String blob=p.getString("session08","");if(blob.isEmpty())return;
 if(!blob.startsWith(Catalog.hosts[0]+"|")){clear(p,api);return;}
 open(key(),blob,api);
 }
 static synchronized void clear(SharedPreferences p,Catalog api){
 api.cookie="";api.accountHost="";p.edit().remove("session08").commit();
 }
}
