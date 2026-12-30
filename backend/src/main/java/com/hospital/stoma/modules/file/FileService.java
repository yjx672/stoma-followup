package com.hospital.stoma.modules.file;

import com.hospital.stoma.common.BizException;
import com.hospital.stoma.common.Db;
import com.hospital.stoma.common.ErrorCode;
import com.hospital.stoma.config.AppProperties;
import com.hospital.stoma.security.AccessAuditService;
import com.hospital.stoma.security.DataScopeService;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class FileService {
    private static final long MAX_BYTES = 10L * 1024 * 1024;
    private static final Set<String> IMAGE_EXT = Set.of("jpg", "jpeg", "png", "gif", "webp", "bmp");
    private static final Set<String> AUDIO_EXT = Set.of("mp3", "m4a", "wav", "ogg", "amr", "aac");
    private static final Set<String> DOC_EXT = Set.of("pdf");

    private final Db db;
    private final DataScopeService scope;
    private final AccessAuditService audit;
    private final AppProperties props;

    public FileService(Db db, DataScopeService scope, AccessAuditService audit, AppProperties props) {
        this.db = db;
        this.scope = scope;
        this.audit = audit;
        this.props = props;
    }

    public Map<String, Object> upload(MultipartFile file, String bizType) {
        if (file == null || file.isEmpty()) throw BizException.badRequest("请选择要上传的文件");
        if (file.getSize() > MAX_BYTES) throw BizException.badRequest("文件大小不能超过 10MB");
        String origName = sanitizeName(file.getOriginalFilename());
        String ext = extension(origName);
        if (!IMAGE_EXT.contains(ext) && !AUDIO_EXT.contains(ext) && !DOC_EXT.contains(ext)) {
            throw BizException.badRequest("仅支持上传图片（jpg/jpeg/png/gif/webp/bmp）、语音（mp3/m4a/wav/ogg/amr/aac）或 PDF 文件");
        }
        Long ownerPatientId = null;
        Long deptId;
        if (scope.isPatient()) {
            ownerPatientId = scope.currentPatientId();
            Map<String, Object> p = db.one("SELECT dept_id FROM patient_profile WHERE id=?", ownerPatientId);
            deptId = p == null ? null : Db.asLong(p.get("deptId"));
        } else {
            scope.requireStaff();
            deptId = scope.deptId();
        }
        LocalDateTime now = LocalDateTime.now();
        String subDir = now.format(DateTimeFormatter.ofPattern("yyyy/MM"));
        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        String relativePath = subDir + "/" + storedName;
        Path root = Paths.get(props.getFileRoot()).toAbsolutePath().normalize();
        Path target = root.resolve(relativePath).normalize();
        if (!target.startsWith(root)) throw BizException.badRequest("非法文件存储路径");
        try {
            Files.createDirectories(target.getParent());
            byte[] bytes = file.getBytes();
            Files.write(target, bytes);
            String sha256 = sha256(bytes);
            String contentType = file.getContentType() == null || file.getContentType().isBlank()
                    ? guessContentType(ext) : file.getContentType();
            String biz = bizType == null || bizType.isBlank() ? "CONSULT" : bizType.trim().toUpperCase();
            long id = db.insert("INSERT INTO file_asset(owner_patient_id, dept_id, biz_type, orig_name, storage_path, content_type, size_bytes, sha256, is_public, " +
                            "create_time, update_time, create_by) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
                    ownerPatientId, deptId, biz, origName, relativePath, contentType, bytes.length, sha256, 0, now, now, scope.current().getUserId());
            audit.log("FILE", "FILE_UPLOAD", "FILE_ASSET", id, "SUCCESS", "上传受控文件 " + origName + "（" + bytes.length + " 字节）", null);
            return db.one("SELECT id, owner_patient_id, dept_id, biz_type, orig_name, content_type, size_bytes, sha256, create_time FROM file_asset WHERE id=?", id);
        } catch (IOException e) {
            try { Files.deleteIfExists(target); } catch (IOException ignored) { }
            throw new IllegalStateException("文件保存失败", e);
        }
    }

    public FileDownload download(Long fileId) {
        Map<String, Object> asset = db.one("SELECT * FROM file_asset WHERE id=? AND deleted=0", fileId);
        if (asset == null) throw BizException.notFound("文件不存在");
        Long ownerPatientId = Db.asLong(asset.get("ownerPatientId"));
        Long fileDeptId = Db.asLong(asset.get("deptId"));
        if (scope.isPatient()) {
            Long patientId = scope.currentPatientId();
            if (ownerPatientId == null || !ownerPatientId.equals(patientId)) {
                throw new org.springframework.security.access.AccessDeniedException("无权下载该文件");
            }
        } else if (scope.current().getRole().equals("DEPT_ADMIN")) {
            if (fileDeptId == null || !fileDeptId.equals(scope.deptId())) {
                throw new org.springframework.security.access.AccessDeniedException("无权下载其他科室文件");
            }
        } else {
            scope.requireStaff();
            if (fileDeptId == null || !fileDeptId.equals(scope.deptId())) {
                throw new org.springframework.security.access.AccessDeniedException("无权下载其他科室文件");
            }
            if (ownerPatientId != null) scope.patientForStaff(ownerPatientId);
        }
        Path root = Paths.get(props.getFileRoot()).toAbsolutePath().normalize();
        Path target = root.resolve(String.valueOf(asset.get("storagePath"))).normalize();
        if (!target.startsWith(root)) throw new org.springframework.security.access.AccessDeniedException("非法文件访问路径");
        if (!Files.exists(target) || !Files.isRegularFile(target)) throw BizException.notFound("文件已丢失");
        try {
            byte[] bytes = Files.readAllBytes(target);
            return new FileDownload(bytes, String.valueOf(asset.get("origName")),
                    asset.get("contentType") == null ? "application/octet-stream" : String.valueOf(asset.get("contentType")));
        } catch (IOException e) {
            throw new IllegalStateException("文件读取失败", e);
        }
    }

    public ByteArrayResource asResource(FileDownload d) {
        return new ByteArrayResource(d.bytes());
    }

    public String encodeFilename(String filename) {
        try {
            return java.net.URLEncoder.encode(filename, java.nio.charset.StandardCharsets.UTF_8).replace("+", "%20");
        } catch (Exception e) {
            return "download";
        }
    }

    private String sanitizeName(String name) {
        if (name == null || name.isBlank()) return "unnamed";
        String base = name.replace('\\', '/');
        int idx = base.lastIndexOf('/');
        if (idx >= 0) base = base.substring(idx + 1);
        base = base.replaceAll("[\\r\\n\\t\\\"\\u0000-\\u001f]", "_").trim();
        if (base.isEmpty()) base = "unnamed";
        return base.length() > 200 ? base.substring(base.length() - 200) : base;
    }

    private String extension(String name) {
        int idx = name.lastIndexOf('.');
        if (idx < 0 || idx == name.length() - 1) return "";
        return name.substring(idx + 1).toLowerCase();
    }

    private String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (Exception e) {
            throw new IllegalStateException("计算文件摘要失败", e);
        }
    }

    private String guessContentType(String ext) {
        if (IMAGE_EXT.contains(ext)) return "image/" + ("jpg".equals(ext) ? "jpeg" : ext);
        if (AUDIO_EXT.contains(ext)) return "audio/" + ext;
        if ("pdf".equals(ext)) return "application/pdf";
        return "application/octet-stream";
    }

    public record FileDownload(byte[] bytes, String filename, String contentType) {
    }
}