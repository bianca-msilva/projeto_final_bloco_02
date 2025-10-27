package com.generation.farmacia.security;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.SignatureException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// Interceptar e pré-processar todas as requisições HTTP, validando o Token antes que a requisição seja processada pela aplicação
@Component  // Gerenciamento automático pelo próprio Spring
public class JwtAuthFilter extends OncePerRequestFilter {  // Executado apenas uma vez para cada requisição; Superclasse

    @Autowired
    private JwtService jwtService;  // De onde vem os métodos para validação de token

    @Autowired
    private UserDetailsServiceImpl userDetailsService;  // Fornece acesso aos dados do usuário autenticado

    // Sobreescreve o método da superclasse
    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, 
                                   @NonNull HttpServletResponse response, 
                                   @NonNull FilterChain filterChain) throws ServletException, IOException {
        
        try {
            String token = extractTokenFromRequest(request);
            
            if (token == null || SecurityContextHolder.getContext().getAuthentication() != null) {
                filterChain.doFilter(request, response);
                return;
            }
            
            processJwtAuthentication(request, token);
            filterChain.doFilter(request, response);
            
        } catch (ExpiredJwtException | SignatureException | MalformedJwtException    // Captura exceções específicas que podem acontecer
        		| UsernameNotFoundException e) {
        	response.setStatus(HttpStatus.UNAUTHORIZED.value());  // Retorna 401 de não autorizado
        }
    }

    private String extractTokenFromRequest(HttpServletRequest request) {
        
    	String authHeader = request.getHeader("Authorization");
        
        if (authHeader != null && authHeader.startsWith("Bearer ") && authHeader.length() > 7) {
            return authHeader.substring(7);
        }
        
        return null;
    }
    
    // Após extração do token
    private void processJwtAuthentication(HttpServletRequest request, String token) {
        
    	String username = jwtService.extractUsername(token);  // Extrair username para buscar detalhes do usuário no sistema
        
        if (username != null && !username.trim().isEmpty()) {  // trim.() remove espaços em branco da String 
            UserDetails userDetails = userDetailsService.loadUserByUsername(username);  // Carrega informações do usuário incluindo permissões
            
            if (jwtService.validateToken(token, userDetails)) {
            	
            	// Se válido o token, cria um objeto
                UsernamePasswordAuthenticationToken authToken =   
                    new UsernamePasswordAuthenticationToken(
                        userDetails, null, userDetails.getAuthorities());
                
                authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));  // Converter a requisição em um formato adequado e compreensível para o filtro.
                
                SecurityContextHolder.getContext().setAuthentication(authToken);
                
            } else {
                throw new RuntimeException("Token JWT inválido ou expirado");
            }
            
        } else {
            throw new RuntimeException("Usuário não pode ser extraído do token JWT");
        }
    }

}