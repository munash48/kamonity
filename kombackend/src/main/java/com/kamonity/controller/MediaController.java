package com.kamonity.controller;

import com.kamonity.model.*;
import com.kamonity.config.WriteAccess;
import com.kamonity.repository.*;
import com.kamonity.service.ReelTranscodeWorker;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/v1/media")
public class MediaController {
    private final UserRepository users;
    private final WriteAccess writeAccess;
    private final MediaAssetRepository media;
    private final MediaDailyViewRepository views;
    private final ReelTranscodeWorker transcoder;
    private final com.kamonity.service.AudioTranscodeWorker audioTranscoder;

    @Value("${media.storage-dir:./uploads}")
    private String storage;

    @Value("${media.ffmpeg:ffmpeg}")
    private String ffmpeg;

    public MediaController(UserRepository users, MediaAssetRepository media, MediaDailyViewRepository views, ReelTranscodeWorker transcoder, com.kamonity.service.AudioTranscodeWorker audioTranscoder, WriteAccess writeAccess) {
        this.users = users;
        this.writeAccess = writeAccess;
        this.media = media;
        this.views = views;
        this.transcoder = transcoder;
        this.audioTranscoder = audioTranscoder;
    }

    @PostMapping("/upload")
    public MediaResponse upload(
            @RequestParam Long userId,
            @RequestParam String kind,
            @RequestParam MultipartFile file,
            @RequestParam(defaultValue = "0") double trimStartSeconds,
            @RequestParam(required = false) Double trimEndSeconds
    ) {
        User owner = writeAccess.requireUser(userId, true);

        boolean photo = "photo".equalsIgnoreCase(kind);
        boolean reel = "reel".equalsIgnoreCase(kind);
        boolean audio = "audio".equalsIgnoreCase(kind);

        if (!photo && !reel && !audio) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose photo, reel, or audio");
        }

        String mime = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        long maxSizeBytes = photo ? 10L * 1024 * 1024 : audio ? 50L * 1024 * 1024 : 100L * 1024 * 1024;

        if (file.getSize() > maxSizeBytes) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    photo ? "Photos must be at most 10 MB" : audio ? "Audio files must be at most 50 MB" : "Reels must be at most 100 MB");
        }

        if (photo) {
            List<String> validImageTypes = List.of("image/jpeg", "image/png", "image/webp");
            if (!validImageTypes.contains(mime)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Photos must be JPEG, PNG, or WebP");
            }
        }

        if (audio) {
            List<String> validAudioTypes = List.of("audio/mpeg", "audio/mp3", "audio/mp4", "audio/x-m4a", "audio/wav", "audio/x-wav", "audio/ogg");
            if (!validAudioTypes.contains(mime)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Audio must be MP3, M4A, WAV, or OGG.");
            }
        }

        if (reel) {
            List<String> validVideoTypes = List.of("video/mp4", "video/quicktime", "video/webm");
            if (!validVideoTypes.contains(mime)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reels must be MP4, MOV, or WebM");
            }
            if (trimStartSeconds < 0 || (trimEndSeconds != null && (trimEndSeconds <= trimStartSeconds || trimEndSeconds - trimStartSeconds > 60))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reel trim range must be at most 60 seconds");
            }
        }

        try {
            byte[] bytes = file.getBytes();
            Path storagePath = Path.of(storage).toAbsolutePath().normalize();
            Files.createDirectories(storagePath);

            if (!signatureMatches(bytes,mime,photo,reel,audio)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"UNSUPPORTED_TYPE: File signature does not match the selected media type.");
            String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            MediaAsset duplicate = media.findFirstByOwner_IdAndMediaTypeAndContentHashAndStatusInAndCreatedAtAfterOrderByCreatedAtDesc(
                    owner.getId(), photo ? "PHOTO" : audio ? "AUDIO" : "REEL", hash,
                    List.of("PROCESSING", "READY"), java.time.Instant.now().minus(java.time.Duration.ofHours(24)));
            if (duplicate != null) return dto(duplicate);
            long todayCount = media.countByOwner_IdAndMediaTypeAndCreatedAtAfter(owner.getId(), photo ? "PHOTO" : audio ? "AUDIO" : "REEL", java.time.LocalDate.now().atStartOfDay(java.time.ZoneId.systemDefault()).toInstant());
            if (todayCount >= 10) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED: Daily upload limit reached.");
            String extension = "";
            if (mime.equals("video/quicktime")) extension = ".mov";
            else if (mime.equals("video/webm") || mime.equals("audio/webm")) extension = ".webm";
            else if (photo) extension = ".img";
            else if (audio) extension = switch (mime) {
                case "audio/mp3" -> ".mp3";
                case "audio/mp4", "audio/x-m4a" -> ".m4a";
                case "audio/wav", "audio/x-wav" -> ".wav";
                case "audio/ogg" -> ".ogg";
                case "audio/aac" -> ".aac";
                case "audio/flac" -> ".flac";
                default -> ".mp3";
            };
            else extension = ".mp4";

            String sourceKey = hash + "-" + java.util.UUID.randomUUID() + "-source" + extension;

            Path source = storagePath.resolve(sourceKey);
            Files.write(source, bytes, StandardOpenOption.CREATE_NEW);

            String originalFilename = file.getOriginalFilename() == null ? "upload" : Path.of(file.getOriginalFilename()).getFileName().toString();
            if (originalFilename.length()>250) originalFilename=originalFilename.substring(originalFilename.length()-250);
            MediaAsset asset = new MediaAsset(owner, photo ? "PHOTO" : audio ? "AUDIO" : "REEL", sourceKey, originalFilename, mime, "PROCESSING");
            asset.setUploadMetadata(bytes.length, hash);
            media.save(asset);

            if (photo) {
                processPhoto(asset, source);
            } else if (audio) {
                audioTranscoder.transcode(asset.getId(), sourceKey);
            } else {
                transcoder.transcode(asset.getId(), sourceKey, trimStartSeconds, trimEndSeconds);
            }

            return dto(asset);
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Media upload failed: " + e.getMessage());
        }
    }

    private boolean signatureMatches(byte[] bytes,String mime,boolean photo,boolean reel,boolean audio){
        if(bytes.length<12)return false;
        String first4=new String(bytes,0,4),at4=new String(bytes,4,4);
        if(photo){if(mime.equals("image/jpeg"))return (bytes[0]&255)==0xff&&(bytes[1]&255)==0xd8&&(bytes[2]&255)==0xff;if(mime.equals("image/png"))return (bytes[0]&255)==0x89&&bytes[1]=='P'&&bytes[2]=='N'&&bytes[3]=='G';return mime.equals("image/webp")&&first4.equals("RIFF")&&new String(bytes,8,4).equals("WEBP");}
        if(reel){if(mime.equals("video/webm"))return (bytes[0]&255)==0x1a&&(bytes[1]&255)==0x45&&(bytes[2]&255)==0xdf&&(bytes[3]&255)==0xa3;return (mime.equals("video/mp4")||mime.equals("video/quicktime"))&&at4.equals("ftyp");}
        if(audio){if(mime.equals("audio/wav")||mime.equals("audio/x-wav"))return first4.equals("RIFF")&&new String(bytes,8,4).equals("WAVE");if(mime.equals("audio/ogg"))return first4.equals("OggS");if(mime.equals("audio/mp4")||mime.equals("audio/x-m4a"))return at4.equals("ftyp");if(mime.equals("audio/mpeg")||mime.equals("audio/mp3"))return first4.equals("ID3")||((bytes[0]&255)==0xff&&(bytes[1]&0xe0)==0xe0);}
        return false;
    }

    private void processPhoto(MediaAsset asset, Path source) throws Exception {
        BufferedImage input = ImageIO.read(source.toFile());
        if (input == null) {
            asset.fail("Unsupported image data");
            media.save(asset);
            return;
        }

        double factor = Math.min(1d, 1080d / Math.max(input.getWidth(), input.getHeight()));
        int w = Math.max(1, (int) Math.round(input.getWidth() * factor));
        int h = Math.max(1, (int) Math.round(input.getHeight() * factor));

        BufferedImage output = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = output.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(input, 0, 0, w, h, Color.WHITE, null);
        g.dispose();

        Path storagePath = Path.of(storage).toAbsolutePath().normalize();
        String outputKey = java.util.UUID.randomUUID().toString().replace("-", "") + ".jpg";
        ImageIO.write(output, "jpg", storagePath.resolve(outputKey).toFile());
        asset.setProcessedSize(Files.size(storagePath.resolve(outputKey)));
        Files.deleteIfExists(source);

        asset.complete(outputKey, null, w, h, null);
        media.save(asset);
    }

    @GetMapping("/feed")
    public List<MediaResponse> feed() {
        return media.findAllByStatusOrderByCreatedAtDesc("READY").stream()
                .filter(a -> a.getMediaType().equals("REEL"))
                .map(this::dto)
                .toList();
    }

    @PostMapping("/{id}/view")
    public ResponseEntity<java.util.Map<String, Boolean>> view(
            @PathVariable Long id,
            @RequestHeader(value = "X-Viewer-Session", required = false) String session
    ) {
        if (!media.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        String key = session == null || session.isBlank() ? "guest" : session.substring(0, Math.min(120, session.length()));
        views.insertIfAbsent(id, key, LocalDate.now());
        return ResponseEntity.ok(java.util.Map.of("accepted", true));
    }

    @GetMapping("/files/{key}")
    public ResponseEntity<Resource> file(@PathVariable String key) {
        if (key.contains("..") || key.contains("/") || key.contains("\\")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        Path storagePath = Path.of(storage).toAbsolutePath().normalize();
        Path path = storagePath.resolve(key).normalize();
        if (!Files.exists(path)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        Resource resource = new FileSystemResource(path);
        MediaType contentType = MediaTypeFactory.getMediaType(resource).orElse(MediaType.APPLICATION_OCTET_STREAM);
        return ResponseEntity.ok()
                .contentType(contentType)
                .cacheControl(CacheControl.maxAge(java.time.Duration.ofDays(365)).cachePublic().immutable())
                .body(resource);
    }

    private MediaResponse dto(MediaAsset a) {
        return new MediaResponse(
                a.getId(),
                a.getMediaType(),
                a.getStatus(),
                "/api/v1/media/files/" + a.getStorageKey(),
                a.getPosterKey() == null ? null : "/api/v1/media/files/" + a.getPosterKey(),
                a.getWidth(),
                a.getHeight(),
                a.getDurationSeconds(),
                a.getFailureReason(),
                a.getOwner().getId(),
                a.getOwner().getName(),
                a.getCreatedAt(),
                a.getSizeBytes(),
                a.getBitrateKbps(),
                a.getLikeCount(),
                a.getReportCount(),
                a.getShareCount(),
                a.getCommentCount(),
                a.isPointsFrozen()
        );
    }

    public record MediaResponse(
            Long id,
            String type,
            String status,
            String url,
            String posterUrl,
            Integer width,
            Integer height,
            Double durationSeconds,
            String failureReason,
            Long ownerId,
            String ownerName,
            java.time.Instant createdAt,
            long sizeBytes,
            Integer bitrateKbps,
            int likeCount,
            int reportCount,
            int shareCount,
            int commentCount,
            boolean pointsFrozen
    ) {}
}