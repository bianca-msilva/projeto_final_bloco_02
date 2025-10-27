package com.generation.farmacia.security;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;


// Validação de token
@Component  // Injeção de dependências automaticamente
public class JwtService {
	
	// Armazena a chave de assinatura do token JWT 
	// Atributos que não podem ser alterados 
    private static final String SECRET = "2d26d6fc60e8b0cad450e177bf71f854c00f59acb8c5dfdc23e3714d476f4155";
    
    // Tempo de duração do Token, após determinado tempo ele expira
    private static final Duration EXPIRATION_DURATION = Duration.ofMinutes(60);
    
    // Criada a partir do atributo SECRET, essa signkey será usada para assinar os token (garante autenticidade)
    private final SecretKey signingKey;
    
    // Construtor utilizado transforma a chave SECRET codificada em Base64 em uma chave segura do tipo SecretKey
    public JwtService() {
        byte[] keyBytes = Decoders.BASE64.decode(SECRET);
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }
    
    // Extração de claims (informações declaradas) do payload de um token JWT, valida e decodifica o token JWT
    private Claims extractAllClaims(String token) {  // Parâmetro que receberá o token vindo do cabeçalho
        return Jwts.parser()  // parse = análise
            .verifyWith(signingKey)
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    // Extrair a data e hora de expiração armazenadas no token JWT, retornado no tipo DATE
    public Date extractExpiration(String token) {
        return extractAllClaims(token).getExpiration();
    }

    // Garantir que um token JWT é válido
    public boolean validateToken(String token, UserDetails userDetails) {  // userDetails contém as informações do usuário autenticado esperado
        Claims claims = extractAllClaims(token); // Claims armazenadas numa variável para posteriores verificações
        return claims.getSubject().equals(userDetails.getUsername()) &&  // pega o sub das claims e compara com as infos do userDetails
               claims.getExpiration().after(new Date());
    }

    // Criar um token JWT para um usuário por meio de seu email (username/usuário)
    public String generateToken(String username) {
        Instant now = Instant.now();
        return Jwts.builder()
            .subject(username)
            .issuedAt(Date.from(now)) // Data de emissão convertida em DATE
            .expiration(Date.from(now.plus(EXPIRATION_DURATION)))
            .signWith(signingKey)
            .compact();  // Token final retornado e compactado numa String
    }
    
}