import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.*;
import java.util.Base64;

/** Run on the owner's trusted computer, outside the repository. Never upload issuer.pem. */
class GenerateIssuer {
 public static void main(String[] args) throws Exception {
  if(args.length!=1)throw new IllegalArgumentException("Usage: java GenerateIssuer.java <new-directory>");
  Path dir=Path.of(args[0]).toAbsolutePath().normalize();
  if(Files.exists(dir))throw new IllegalArgumentException("Choose a new folder; existing keys are never overwritten.");
  if(!Files.isDirectory(dir.getParent()))throw new IllegalArgumentException("Parent folder must exist.");
  if(Files.getFileStore(dir.getParent()).supportsFileAttributeView("posix"))
   Files.createDirectory(dir,PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------")));
  else Files.createDirectory(dir);
  KeyPairGenerator gen=KeyPairGenerator.getInstance("RSA");gen.initialize(3072,new SecureRandom());
  KeyPair pair=gen.generateKeyPair();
  String pem="-----BEGIN PRIVATE KEY-----\n"+Base64.getMimeEncoder(64,new byte[]{10}).encodeToString(pair.getPrivate().getEncoded())+"\n-----END PRIVATE KEY-----\n";
  Path privatePath=dir.resolve("issuer.pem");
  if(Files.getFileStore(dir).supportsFileAttributeView("posix"))
   Files.createFile(privatePath,PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
  else Files.createFile(privatePath);
  Files.writeString(privatePath,pem,StandardCharsets.US_ASCII,StandardOpenOption.WRITE);
  Files.writeString(dir.resolve("public-key.txt"),Base64.getEncoder().encodeToString(pair.getPublic().getEncoded()),StandardCharsets.US_ASCII,StandardOpenOption.CREATE_NEW);
  byte[] data="AMEN-ISSUER-SELF-TEST".getBytes(StandardCharsets.US_ASCII);
  Signature sig=Signature.getInstance("SHA256withRSA");sig.initSign(pair.getPrivate());sig.update(data);byte[] signature=sig.sign();
  sig.initVerify(pair.getPublic());sig.update(data);if(!sig.verify(signature))throw new IllegalStateException("Key self-test failed");
  System.out.println("Keys created and verified in "+dir);
  System.out.println("Public key only: public-key.txt -> AMEN_LICENSE_PUBLIC_KEY.");
  System.out.println("Private: issuer.pem -> administrator cabinet only. Keep in a private folder; backup securely.");
 }
}
