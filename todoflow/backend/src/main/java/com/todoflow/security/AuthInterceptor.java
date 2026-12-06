package com.todoflow.security;
 
import com.todoflow.common.BusinessException;
import com.todoflow.common.UserContext;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
 
import java.util.Arrays;
 
/**
 * 登录与角色校验拦截器
 * 1. 解析 Authorization: Bearer <token>，写入 UserContext
 * 2. 校验 @RequireRole 声明的角色，不满足抛 403
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {
 
    private final JwtUtil jwtUtil;
 
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
 
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        String token = header.substring(7);
 
        Claims claims;
        try {
            claims = jwtUtil.parse(token);
        } catch (Exception e) {
            throw new BusinessException(401, "登录凭证无效，请重新登录");
        }
 
        Long userId = Long.valueOf(claims.getSubject());
        String username = claims.get("username", String.class);
        String role = claims.get("role", String.class);
        UserContext.set(userId, username, role);
 
        RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (requireRole == null) {
            requireRole = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
        }
        if (requireRole != null) {
            boolean allowed = Arrays.stream(requireRole.value())
                    .anyMatch(r -> r.equalsIgnoreCase(role));
            if (!allowed) {
                throw new BusinessException(403, "权限不足，该操作仅限管理员");
            }
        }
        return true;
    }
 
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
    }
}
