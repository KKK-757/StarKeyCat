package local.passkey.switcher;
import android.content.SharedPreferences;
import android.security.keystore.*;
import java.security.*;
import java.security.cert.*;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import javax.security.auth.x500.X500Principal;
import org.bouncycastle.x509.X509V3CertificateGenerator;

// Conscrypt receives a conventional TLS key. Only an encrypted copy goes to disk.
final class Identity {
 final PrivateKey key;
 final X509Certificate cert;
 Identity(SharedPreferences prefs)throws Exception{
  KeyStore store=LocalAdb.keys();
  String alias=LocalAdb.ALIAS;
  String encoded=prefs.getString("identity",null);
  if(!store.containsAlias(alias)){
   if(encoded!=null)throw new KeyStoreException("请清除本机配对凭据后重新配对");
   KeyGenerator gen=KeyGenerator.getInstance("AES","AndroidKeyStore");
   gen.init(new KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
    .setBlockModes("GCM").setEncryptionPaddings("NoPadding").setKeySize(256).build());
   gen.generateKey();
  }
  Key master=store.getKey(alias,null);
  Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
  if(encoded==null){
   KeyPairGenerator gen=KeyPairGenerator.getInstance("RSA");gen.initialize(2048);
   KeyPair pair=gen.generateKeyPair();key=pair.getPrivate();
   X509V3CertificateGenerator x=new X509V3CertificateGenerator();
   X500Principal name=new X500Principal("CN=PasskeySwitch");
   x.setIssuerDN(name);x.setSubjectDN(name);x.setSerialNumber(java.math.BigInteger.ONE);
   x.setNotBefore(new Date(System.currentTimeMillis()-86400000L));
   x.setNotAfter(new Date(System.currentTimeMillis()+315360000000L));
   x.setPublicKey(pair.getPublic());x.setSignatureAlgorithm("SHA256withRSA");
   cert=x.generate(key);
   cipher.init(Cipher.ENCRYPT_MODE,master);
   Base64.Encoder enc=Base64.getEncoder();
   String record=enc.encodeToString(cipher.getIV())+"."+enc.encodeToString(cipher.doFinal(key.getEncoded()))+"."+enc.encodeToString(cert.getEncoded());
   if(!prefs.edit().putString("identity",record).putBoolean("hasKey",true).commit())throw new KeyStoreException("无法保存配对凭据");
  }else{
   String[] parts=encoded.split("[.]");Base64.Decoder dec=Base64.getDecoder();
   cipher.init(Cipher.DECRYPT_MODE,master,new GCMParameterSpec(128,dec.decode(parts[0])));
   byte[] bytes=cipher.doFinal(dec.decode(parts[1]));
   try{key=KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(bytes));}
   finally{Arrays.fill(bytes,(byte)0);}
   cert=(X509Certificate)CertificateFactory.getInstance("X.509").generateCertificate(new java.io.ByteArrayInputStream(dec.decode(parts[2])));
  }
 }
}
