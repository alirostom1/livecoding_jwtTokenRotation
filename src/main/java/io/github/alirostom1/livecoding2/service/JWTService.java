package io.github.alirostom1.livecoding2.service;

import io.github.alirostom1.livecoding2.dto.TokenPair;
import io.github.alirostom1.livecoding2.model.User;
import io.github.alirostom1.livecoding2.repository.UserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.security.Key;
import java.time.Duration;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class JWTService {
    @Value("${jwt.secret}")
    private String JWT_SECRET;

    @Value("${jwt.access.ttl}")
    private long JWT_ACCESS_TTL;

    @Value("${jwt.refresh.ttl}")
    private long JWT_REFRESH_TTL;

    private final RedisTemplate<String,String> template;

    private final String ACTIVE_PREFIX="refresh:active:"; // refresh:active:{userId} -> refreshToken

    private final UserRepository userRepository;

    private Key getSigningKey(){
        byte[] keyBytes = Decoders.BASE64.decode(JWT_SECRET);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public TokenPair generateTokenPair(User user){
        // ACCESS TOKEN GENERATION
        HashMap<String,Object> accessClaims = new HashMap<>();
        accessClaims.put("role",user.getAuthorities().stream().map(GrantedAuthority::getAuthority).findFirst().orElse("USER"));
        accessClaims.put("email",user.getEmail());
        accessClaims.put("type","access");
        String accessToken = buildToken(accessClaims,user.getId().toString(),JWT_ACCESS_TTL);

        // REFRESH TOKEN GENERATION
        HashMap<String,Object> refreshClaims = new HashMap<>();
        refreshClaims.put("role",user.getAuthorities().stream().map(GrantedAuthority::getAuthority).findFirst().orElse("USER"));
        refreshClaims.put("email",user.getEmail());
        refreshClaims.put("type","refresh");
        String refreshToken = buildToken(refreshClaims,user.getId().toString(),JWT_REFRESH_TTL);

        String activeKey = ACTIVE_PREFIX + user.getId();
        template.opsForValue().set(activeKey,refreshToken, Duration.ofSeconds(JWT_REFRESH_TTL));


        return TokenPair.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .accessTokenExpiresIn(JWT_ACCESS_TTL)
                .refreshTokenExpiresIn(JWT_REFRESH_TTL)
                .build();
    }

    private String buildToken(Map<String,Object> extraClaims, String subject, long expiration){
        return Jwts.builder()
                .claims(extraClaims)
                .subject(subject)
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getSigningKey())
                .compact();
    }
    public Claims extractClaims(String token){
        return parseClaims(token);
    }
    private Claims parseClaims(String token){
        return Jwts.parser()
                .verifyWith((SecretKey) getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
    public boolean isExpired(Claims claims){
        return claims.getExpiration().before(new Date());
    }

    public boolean validateAccessToken(String token){
        try{
            Claims claims = parseClaims(token);
            return claims.get("type").equals("access") && !isExpired(claims);
        }catch(Exception e){
            return false;
        }
    }
    public boolean validateRefreshToken(String token){
        try{
            Claims claims = parseClaims(token);
            return claims.get("type").equals("refresh") && !isExpired(claims);
        }catch(Exception e){
            return false;
        }
    }
    public TokenPair validateAndRotateToken(String token){
        if(!validateRefreshToken(token)){
            throw new RuntimeException("Token expired or invalid!");
        }
        Claims claims  = parseClaims(token);
        Long userId = Long.valueOf(claims.getSubject());
        String activeKey = ACTIVE_PREFIX + userId;
        String activeToken = template.opsForValue().get(activeKey);
        if(activeToken == null || !activeToken.equals(token)){
            throw new RuntimeException("Token already used");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User with token not found!"));
        return generateTokenPair(user);
    }

    public void invalidateTokens(Long userId){
        String activeKey = ACTIVE_PREFIX + userId;
        template.delete(activeKey);
    }

}
