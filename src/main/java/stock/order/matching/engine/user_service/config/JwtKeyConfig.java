package stock.order.matching.engine.user_service.config;

import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;

/**
 * Tokens are signed with RS256. Other services verify them with the public key
 * from
 * /.well-known/jwks.json, so they never hold a signing secret.
 */
@Configuration
public class JwtKeyConfig {

    private static final Logger log = LoggerFactory.getLogger(JwtKeyConfig.class);

    // Beans for JWT signing and verification
    @Bean
    // RSAKey is used by the NimbusJwtEncoder to sign the tokens
    public RSAKey rsaKey(JwtProperties props) throws Exception {
        if (hasText(props.privateKey()) && hasText(props.publicKey())) {
            KeyFactory kf = KeyFactory.getInstance("RSA");
            RSAPrivateKey priv = (RSAPrivateKey) kf.generatePrivate(
                    new PKCS8EncodedKeySpec(pemBody(props.privateKey())));
            RSAPublicKey pub = (RSAPublicKey) kf.generatePublic(
                    new X509EncodedKeySpec(pemBody(props.publicKey())));
            return new RSAKey.Builder(pub).privateKey(priv).keyIDFromThumbprint().build();
        }
        log.warn("No JWT key configured: generating a temporary RSA key. "
                + "All tokens become invalid when this service restarts.");
        return generateKey();
    }

    //
    @Bean
    // JWKSource is used by the NimbusJwtEncoder to sign the tokens
    // and by the NimbusJwtDecoder to verify them.
    public JWKSource<SecurityContext> jwkSource(RSAKey rsaKey) {
        return new ImmutableJWKSet<>(new JWKSet(rsaKey));
    }

    @Bean
    // JwtEncoder is used to sign the tokens
    public JwtEncoder jwtEncoder(JWKSource<SecurityContext> jwkSource) {
        return new NimbusJwtEncoder(jwkSource);
    }

    @Bean
    // JwtDecoder is used to verify the tokens
    public JwtDecoder jwtDecoder(RSAKey rsaKey, JwtProperties props) throws JOSEException {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(rsaKey.toRSAPublicKey()).build();
        OAuth2TokenValidator<Jwt> validator = new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(props.issuer()));
        decoder.setJwtValidator(validator);
        return decoder;
    }

    // Generates a new RSA key pair. This is used when no keys are configured in the
    // application properties.
    // The generated key pair is not persisted, so all tokens become invalid when
    // the service restarts. This is useful for development and testing, but not for
    // production.
    public static RSAKey generateKey() throws Exception {
        KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
        gen.initialize(2048);
        KeyPair kp = gen.generateKeyPair();
        return new RSAKey.Builder((RSAPublicKey) kp.getPublic())
                .privateKey(kp.getPrivate())
                .keyIDFromThumbprint()
                .build();
    }

    // Extracts the body of a PEM-encoded key and decodes it from Base64. This is
    // used to load the private and public keys from the application properties.
    private static byte[] pemBody(String pem) {
        String body = pem.replaceAll("-----(BEGIN|END)[A-Z ]+-----", "").replaceAll("\\s", "");
        return Base64.getDecoder().decode(body);
    }

    // Checks if a string is not null and not blank. This is used to check if the
    // private and public keys are configured in the application properties.
    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}