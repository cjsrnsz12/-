package kr.abyss.helper;
import org.json.JSONObject;
public class PublicErrorsTest {
    static void check(boolean v) { if(!v) throw new AssertionError(); }
    public static void main(String[] args) throws Exception {
        check("냥이".equals(PublicErrors.nickname(" 냥이 ")));
        for(String bad:new String[]{"", " ", "a\nname", "cat\u200b", "123456789012345678901"}) {
            boolean rejected=false; try { PublicErrors.nickname(bad); } catch(IllegalArgumentException e) { rejected=true; } check(rejected);
        }
        String safe=PublicErrors.scrub("Bearer abc.def.ghi\npassword=HIDDEN_TEST\n/home/Alice/a\nC:\\Users\\Bob\\a\nx@y.com\nplain log",8000);
        for(String secret:new String[]{"abc.def.ghi","HIDDEN_TEST","Alice","Bob","x@y.com"})check(!safe.contains(secret));
        check(safe.contains("plain log"));check(PublicErrors.scrub(new String(new char[9000]).replace('\0','x'),8000).length()==8000);
        System.out.println("Android report nickname and redaction checks passed");
        if(args.length>0 && args[0].equals("--live")) {
            // Test adapter for the execution environment's authenticated HTTPS proxy CA.
            String bundle=System.getenv("SSL_CERT_FILE");
            if(bundle!=null) {
                java.security.KeyStore trust=java.security.KeyStore.getInstance(java.security.KeyStore.getDefaultType());trust.load(null,null);
                java.security.cert.CertificateFactory certificates=java.security.cert.CertificateFactory.getInstance("X.509");
                try(java.io.InputStream in=new java.io.FileInputStream(bundle)) {
                    int n=0;for(java.security.cert.Certificate cert:certificates.generateCertificates(in))trust.setCertificateEntry("test-ca-"+(n++),cert);
                }
                javax.net.ssl.TrustManagerFactory factory=javax.net.ssl.TrustManagerFactory.getInstance(javax.net.ssl.TrustManagerFactory.getDefaultAlgorithm());factory.init(trust);
                javax.net.ssl.SSLContext tls=javax.net.ssl.SSLContext.getInstance("TLS");tls.init(null,factory.getTrustManagers(),null);
                javax.net.ssl.HttpsURLConnection.setDefaultSSLSocketFactory(tls.getSocketFactory());
            }
            JSONObject result=PublicErrors.call(new JSONObject().put("op","errors_list").put("offset",0));
            check(result.getBoolean("ok"));check(result.getJSONArray("reports")!=null);
            System.out.println("Actual Android Java public archive API read passed; no reports submitted");
        }
    }
}
