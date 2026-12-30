package com.hospital.stoma.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.stoma.common.ApiResponse;
import com.hospital.stoma.common.Db;
import com.hospital.stoma.common.ErrorCode;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtService jwtService;
    private final Db db;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public JwtAuthenticationFilter(JwtService jwtService, Db db) {
        this.jwtService = jwtService;
        this.db = db;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.equals("/api/health")
                || path.equals("/api/auth/staff/login")
                || path.startsWith("/api/public/")
                || path.equals("/error");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            chain.doFilter(request, response);
            return;
        }
        String token = header.substring(7).trim();
        try {
            Claims claims = jwtService.parse(token);
            Long userId = Db.asLong(claims.get("userId"));
            Integer tokenVersion = Db.asInt(claims.get("tokenVersion"));
            Map<String, Object> user = db.one("SELECT id, user_type, status, dept_id, token_version FROM sys_user WHERE id=? AND deleted=0", userId);
            boolean patientRole = "PATIENT".equals(claims.get("role"));
            if (user == null || !"ACTIVE".equals(user.get("status")) || !user.get("tokenVersion").equals(tokenVersion)) {
                writeUnauthorized(response, patientRole ? ErrorCode.PATIENT_TOKEN_INVALID : ErrorCode.UNAUTHORIZED,
                        patientRole ? "登录状态已失效，请联系医护人员重新出示绑定码" : "登录已过期，请重新登录");
                return;
            }
            String userType = String.valueOf(user.get("userType"));
            String role;
            Long staffId = null;
            if ("PATIENT".equals(userType)) {
                role = "PATIENT";
            } else {
                List<Map<String, Object>> roles = db.list("SELECT r.role_code FROM sys_user_role ur JOIN sys_role r ON r.id=ur.role_id " +
                        "WHERE ur.user_id=? AND ur.deleted=0 AND r.deleted=0 AND r.status=1", userId);
                role = roles.stream().map(m -> String.valueOf(m.get("roleCode")))
                        .filter(r -> r.equals("DEPT_ADMIN") || r.equals("MEDICAL"))
                        .sorted((a, b) -> a.equals("DEPT_ADMIN") ? -1 : b.equals("DEPT_ADMIN") ? 1 : 0)
                        .findFirst().orElse(null);
                if (role == null) {
                    writeUnauthorized(response, ErrorCode.FORBIDDEN, "当前账号未分配有效角色");
                    return;
                }
                staffId = Db.asLong(db.str("SELECT id FROM org_staff_profile WHERE user_id=? AND deleted=0", userId));
            }
            Long deptId = Db.asLong(user.get("deptId"));
            Integer dbTokenVersion = Db.asInt(user.get("tokenVersion"));
            AuthPrincipal principal = new AuthPrincipal(userId, role, deptId, dbTokenVersion, staffId);
            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                    principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(auth);

            if (jwtService.shouldRenew(claims)) {
                String renewed = jwtService.createToken(userId, role, deptId, dbTokenVersion);
                response.setHeader("X-New-Token", renewed);
                response.setHeader("Access-Control-Expose-Headers", "X-New-Token");
            }
            chain.doFilter(request, response);
        } catch (Exception e) {
            SecurityContextHolder.clearContext();
            String headerRole = header.startsWith("Bearer ") ? null : null;
            int code = ErrorCode.UNAUTHORIZED;
            String msg = "登录已过期，请重新登录";
            String uri = request.getRequestURI();
            if (uri.startsWith("/api/patient/")) {
                code = ErrorCode.PATIENT_TOKEN_INVALID;
                msg = "登录状态已失效，请联系医护人员重新出示绑定码";
            }
            writeUnauthorized(response, code, msg);
        }
    }

    private void writeUnauthorized(HttpServletResponse response, int code, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(ApiResponse.failure(code, message)));
    }
}