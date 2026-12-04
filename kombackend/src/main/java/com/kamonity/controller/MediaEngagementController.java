package com.kamonity.controller;

import com.kamonity.config.WriteAccess;
import com.kamonity.model.*;
import com.kamonity.repository.*;
import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@RestController
@RequestMapping("/api/v1/media")
public class MediaEngagementController {
    private final JdbcTemplate db;
    private final UserRepository users;
    private final MediaAssetRepository media;
    private final PointTransactionRepository points;
    private final AuditEventRepository audit;
    private final WriteAccess access;
    private final com.kamonity.service.PointsRealtimePublisher pointUpdates;

    public MediaEngagementController(JdbcTemplate db, UserRepository users, MediaAssetRepository media,
            PointTransactionRepository points, AuditEventRepository audit, WriteAccess access,com.kamonity.service.PointsRealtimePublisher pointUpdates) {
        this.db=db; this.users=users; this.media=media; this.points=points; this.audit=audit; this.access=access;this.pointUpdates=pointUpdates;
    }

    @GetMapping
    @Transactional(readOnly=true)
    public Map<String,Object> list(@RequestParam String kind, @RequestParam(required=false) Long cursor,
                                   @RequestParam(defaultValue="10") int size) {
        String type=switch(kind.toUpperCase(Locale.ROOT)){case "REEL"->"REEL";case "PICTURE"->"PHOTO";case "AUDIO"->"AUDIO";default->throw bad("UNSUPPORTED_KIND");};
        int limit=Math.max(1,Math.min(size,10));
        long viewer=viewerId();
        String sql=cursor==null?"SELECT a.id FROM media_assets a WHERE a.media_type=? AND a.status='READY' AND a.deleted_at IS NULL ORDER BY a.created_at DESC,a.id DESC LIMIT ?":"SELECT a.id FROM media_assets a WHERE a.media_type=? AND a.status='READY' AND a.deleted_at IS NULL AND (a.created_at<(SELECT c.created_at FROM media_assets c WHERE c.id=?) OR (a.created_at=(SELECT c.created_at FROM media_assets c WHERE c.id=?) AND a.id<?)) ORDER BY a.created_at DESC,a.id DESC LIMIT ?";
        List<Long> ids=cursor==null?db.query(sql,(rs,n)->rs.getLong(1),type,limit+1):db.query(sql,(rs,n)->rs.getLong(1),type,cursor,cursor,cursor,limit+1);
        boolean more=ids.size()>limit;if(more)ids=ids.subList(0,limit);
        List<Map<String,Object>> items=ids.stream().map(id->item(id,viewer)).toList();
        return Map.of("items",items,"nextCursor",more?ids.get(ids.size()-1):0,"hasMore",more);
    }

    @GetMapping("/{id}") @Transactional(readOnly=true)
    public Map<String,Object> detail(@PathVariable long id){return item(id,viewerId());}

    @PostMapping("/audio-link") @Transactional
    public Map<String,Object> addAudioLink(@RequestBody AudioLinkInput request){
        User owner=access.requireUser(null,true);
        String raw=request.url()==null?"":request.url().trim();
        java.net.URI uri;
        try{uri=java.net.URI.create(raw);}catch(IllegalArgumentException ex){throw bad("INVALID_AUDIO_URL");}
        String scheme=uri.getScheme()==null?"":uri.getScheme().toLowerCase(Locale.ROOT);
        String host=uri.getHost()==null?"":uri.getHost().toLowerCase(Locale.ROOT);
        String path=uri.getPath()==null?"":uri.getPath().toLowerCase(Locale.ROOT);
        boolean supported=Set.of(".mp3",".m4a",".mp4",".aac",".ogg",".oga",".wav",".flac",".opus",".webm").stream().anyMatch(path::endsWith);
        if(!scheme.equals("https")||host.isBlank()||uri.getUserInfo()!=null||!supported)throw bad("A direct audio file URL ending in a supported audio extension is required.");
        if(raw.length()>2000)throw bad("AUDIO_URL_TOO_LONG");
        try{
            java.net.InetAddress[] addresses=java.net.InetAddress.getAllByName(host);
            if(addresses.length==0||java.util.Arrays.stream(addresses).anyMatch(a->a.isAnyLocalAddress()||a.isLoopbackAddress()||a.isLinkLocalAddress()||a.isSiteLocalAddress()||a.isMulticastAddress()))throw bad("A public audio host is required.");
            java.net.HttpURLConnection connection=(java.net.HttpURLConnection)uri.toURL().openConnection();
            connection.setRequestMethod("HEAD");connection.setConnectTimeout(3000);connection.setReadTimeout(3000);connection.setInstanceFollowRedirects(false);connection.setRequestProperty("User-Agent","Kamonity-Podcast/1.0");
            int response=connection.getResponseCode();String contentType=connection.getContentType()==null?"":connection.getContentType().toLowerCase(Locale.ROOT);
            if(response<200||response>=300||!contentType.startsWith("audio/")&&!contentType.equals("application/ogg"))throw bad("The URL must respond with a direct audio file.");
            connection.disconnect();
        }catch(ResponseStatusException ex){throw ex;}catch(Exception ex){throw bad("The audio URL could not be verified. Use a publicly reachable direct audio file.");}
        String title=Jsoup.clean(request.title()==null?"":request.title(),Safelist.none()).trim();
        if(title.isBlank()||title.length()>200)throw bad("AUDIO_TITLE_REQUIRED");
        String hash;
        try{hash=java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(raw.getBytes(java.nio.charset.StandardCharsets.UTF_8)));}catch(java.security.NoSuchAlgorithmException ex){throw new IllegalStateException(ex);}
        int existing=db.queryForObject("SELECT COUNT(*) FROM media_assets WHERE owner_user_id=? AND media_type='AUDIO' AND external_url=? AND deleted_at IS NULL",Integer.class,owner.getId(),raw);
        if(existing>0)throw conflict("AUDIO_LINK_ALREADY_ADDED");
        long today=countOwnerTypeToday(owner.getId());
        if(today>=10)throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"RATE_LIMITED: Daily upload limit reached.");
        String key="external-"+java.util.UUID.randomUUID()+".audio";
        MediaAsset asset=new MediaAsset(owner,"AUDIO",key,title,"audio/mpeg","READY");
        asset.setExternalUrl(raw);asset.setUploadMetadata(0,hash);media.save(asset);
        audit.save(new AuditEvent(owner,"PODCAST_AUDIO_LINK_ADDED","MEDIA_ITEM",Long.toString(asset.getId()),"{}"));
        return item(asset.getId(),owner.getId());
    }

    private long countOwnerTypeToday(long ownerId){return db.queryForObject("SELECT COUNT(*) FROM media_assets WHERE owner_user_id=? AND media_type='AUDIO' AND created_at>=?",Long.class,ownerId,java.sql.Timestamp.from(java.time.LocalDate.now().atStartOfDay(java.time.ZoneId.systemDefault()).toInstant()));}

    @DeleteMapping("/{id}") @Transactional
    public Map<String,Object> delete(@PathVariable long id){User actor=access.requireUser(null,true);Map<String,Object> item=item(id,actor.getId());if(!actor.getId().equals(item.get("ownerId")))throw forbidden("OWNER_REQUIRED");db.update("UPDATE media_assets SET status='DELETED',deleted_at=CURRENT_TIMESTAMP(6),updated_at=CURRENT_TIMESTAMP(6) WHERE id=?",id);audit.save(new AuditEvent(actor,"MEDIA_DELETED","MEDIA_ITEM",Long.toString(id),"{}"));return Map.of("deleted",true);}

    @PutMapping("/{id}/like") @Transactional
    public Map<String,Object> like(@PathVariable long id){User actor=access.requireUser(null,true);Map<String,Object> item=actionable(id);if(actor.getId().equals(item.get("ownerId")))throw conflict("OWN_ITEM");int n=db.update("INSERT IGNORE INTO media_likes(media_asset_id,user_id) VALUES(?,?)",id,actor.getId());if(n==0)throw conflict("ALREADY_LIKED");db.update("UPDATE media_assets SET like_count=like_count+1 WHERE id=?",id);reward(actor,item,"MEDIA_LIKED",0.5,id);return item(id,actor.getId());}

    @DeleteMapping("/{id}/like") @Transactional
    public Map<String,Object> unlike(@PathVariable long id){User actor=access.requireUser(null,true);Map<String,Object> item=actionable(id);if(actor.getId().equals(item.get("ownerId")))throw conflict("OWN_ITEM");int n=db.update("DELETE FROM media_likes WHERE media_asset_id=? AND user_id=?",id,actor.getId());if(n>0){db.update("UPDATE media_assets SET like_count=GREATEST(0,like_count-1) WHERE id=?",id);reward(actor,item,"MEDIA_LIKE_REMOVED",-0.5,id);}return item(id,actor.getId());}

    @PostMapping("/{id}/share") @Transactional
    public Map<String,Object> share(@PathVariable long id){User actor=access.requireUser(null,true);Map<String,Object> item=actionable(id);if(actor.getId().equals(item.get("ownerId")))throw conflict("OWN_ITEM");if(db.update("INSERT IGNORE INTO media_shares(media_asset_id,user_id) VALUES(?,?)",id,actor.getId())==0)throw conflict("ALREADY_SHARED");db.update("UPDATE media_assets SET share_count=share_count+1 WHERE id=?",id);reward(actor,item,"MEDIA_SHARED",0.5,id);audit.save(new AuditEvent(actor,"MEDIA_SHARED","MEDIA_ITEM",Long.toString(id),"{}"));return item(id,actor.getId());}

    @GetMapping("/{id}/comments") @Transactional(readOnly=true)
    public Map<String,Object> comments(@PathVariable long id,@RequestParam(required=false)Long cursor,@RequestParam(defaultValue="20")int size){viewerId();actionable(id);int limit=Math.max(1,Math.min(size,20));String sql=cursor==null?"SELECT c.id,c.media_asset_id itemId,c.author_id authorId,u.name authorName,u.avatar_url authorAvatarUrl,c.body,c.status,c.report_count reportCount,c.created_at createdAt FROM media_comments c JOIN users u ON u.id=c.author_id WHERE c.media_asset_id=? AND c.status='ACTIVE' AND c.deleted_at IS NULL ORDER BY c.created_at DESC,c.id DESC LIMIT ?":"SELECT c.id,c.media_asset_id itemId,c.author_id authorId,u.name authorName,u.avatar_url authorAvatarUrl,c.body,c.status,c.report_count reportCount,c.created_at createdAt FROM media_comments c JOIN users u ON u.id=c.author_id WHERE c.media_asset_id=? AND c.status='ACTIVE' AND c.deleted_at IS NULL AND (c.created_at<(SELECT older.created_at FROM media_comments older WHERE older.id=?) OR (c.created_at=(SELECT older.created_at FROM media_comments older WHERE older.id=?) AND c.id<?)) ORDER BY c.created_at DESC,c.id DESC LIMIT ?";Object[] params=cursor==null?new Object[]{id,limit+1}:new Object[]{id,cursor,cursor,cursor,limit+1};List<Map<String,Object>> rows=db.query(sql,(rs,n)->{Map<String,Object> m=new LinkedHashMap<>();m.put("id",rs.getLong("id"));m.put("itemId",rs.getLong("itemId"));m.put("authorId",rs.getLong("authorId"));m.put("authorName",rs.getString("authorName"));m.put("authorAvatarUrl",rs.getString("authorAvatarUrl"));m.put("body",rs.getString("body"));m.put("status",rs.getString("status"));m.put("reportCount",rs.getInt("reportCount"));m.put("createdAt",rs.getTimestamp("createdAt").toInstant());return m;},params);boolean more=rows.size()>limit;if(more)rows=rows.subList(0,limit);return Map.of("items",rows,"nextCursor",more?rows.get(rows.size()-1).get("id"):0,"hasMore",more);}

    @PostMapping("/{id}/comments") @Transactional
    public Map<String,Object> addComment(@PathVariable long id,@RequestBody CommentInput request){User actor=access.requireUser(null,true);Map<String,Object> item=actionable(id);if(actor.getId().equals(item.get("ownerId")))throw conflict("OWN_ITEM");String body=Jsoup.clean(request.body()==null?"":request.body(),Safelist.none()).trim();if(body.isEmpty()||body.length()>500)throw bad("COMMENT_LENGTH_INVALID");db.update("INSERT INTO media_comments(media_asset_id,author_id,body) VALUES(?,?,?)",id,actor.getId(),body);long commentId=db.queryForObject("SELECT LAST_INSERT_ID()",Long.class);db.update("UPDATE media_assets SET comment_count=comment_count+1 WHERE id=?",id);reward(actor,item,"MEDIA_COMMENTED",0.5,commentId);audit.save(new AuditEvent(actor,"MEDIA_COMMENT_CREATED","MEDIA_ITEM",Long.toString(id),"{}"));return db.queryForObject("SELECT c.id,c.media_asset_id itemId,c.author_id authorId,u.name authorName,u.avatar_url authorAvatarUrl,c.body,c.status,c.report_count reportCount,c.created_at createdAt FROM media_comments c JOIN users u ON u.id=c.author_id WHERE c.id=?",(rs,n)->{Map<String,Object> m=new LinkedHashMap<>();m.put("id",rs.getLong("id"));m.put("itemId",rs.getLong("itemId"));m.put("authorId",rs.getLong("authorId"));m.put("authorName",rs.getString("authorName"));m.put("authorAvatarUrl",rs.getString("authorAvatarUrl"));m.put("body",rs.getString("body"));m.put("status",rs.getString("status"));m.put("reportCount",rs.getInt("reportCount"));m.put("createdAt",rs.getTimestamp("createdAt").toInstant());return m;},commentId);}



    @PostMapping("/{id}/report") @Transactional
    public Map<String,Object> report(@PathVariable long id,@RequestBody ReportInput request){User actor=access.requireUser(null,true);Map<String,Object> item=actionable(id);if(actor.getId().equals(item.get("ownerId")))throw conflict("OWN_ITEM");return reportTarget(id,null,actor,request);}

    @PostMapping("/{id}/comments/{commentId}/report") @Transactional
    public Map<String,Object> reportComment(@PathVariable long id,@PathVariable long commentId,@RequestBody ReportInput request){User actor=access.requireUser(null,true);Map<String,Object> target=db.query("SELECT c.author_id authorId,a.owner_user_id ownerId FROM media_comments c JOIN media_assets a ON a.id=c.media_asset_id WHERE c.id=? AND c.media_asset_id=? AND c.status='ACTIVE' AND c.deleted_at IS NULL",rs->rs.next()?Map.of("authorId",rs.getLong("authorId"),"ownerId",rs.getLong("ownerId")):null,commentId,id);if(target==null)throw notFound();if(actor.getId().equals(target.get("authorId")))throw conflict("OWN_ITEM");return reportTarget(id,commentId,actor,request);}

    private Map<String,Object> reportTarget(long id,Long commentId,User actor,ReportInput req){String reason=req.reasonCode()==null?"":req.reasonCode().toUpperCase(Locale.ROOT);if(!Set.of("SPAM","ABUSE","MISINFORMATION","HARASSMENT","OTHER").contains(reason))throw bad("INVALID_REPORT_REASON");int n=db.update("INSERT IGNORE INTO media_reports(media_asset_id,comment_id,reporter_id,reason_code,details) VALUES(?,?,?,?,?)",id,commentId,actor.getId(),reason,clean(req.details()));if(n==0)throw conflict("ALREADY_REPORTED");String column=commentId==null?"media_asset_id":"comment_id";long target=commentId==null?id:commentId;int total=db.queryForObject("SELECT COUNT(*) FROM media_reports WHERE "+column+"=?",Integer.class,target);int hour=db.queryForObject("SELECT COUNT(*) FROM media_reports WHERE "+column+"=? AND created_at>=DATE_SUB(CURRENT_TIMESTAMP(6),INTERVAL 1 HOUR)",Integer.class,target);long ownerId=((Number)item(id,actor.getId()).get("ownerId")).longValue();boolean frozen=commentId==null?Boolean.TRUE.equals(item(id,actor.getId()).get("pointsFrozen")):Boolean.TRUE.equals(db.queryForObject("SELECT points_frozen FROM media_comments WHERE id=?",Boolean.class,commentId));if(total<10){if(commentId==null)db.update("UPDATE media_assets SET report_count=report_count+1 WHERE id=?",id);else db.update("UPDATE media_comments SET report_count=report_count+1 WHERE id=?",commentId);if(!frozen){User owner=users.findById(ownerId).orElseThrow();owner.addPoints(-0.5);points.save(new PointTransaction(actor,owner,null,commentId==null?"MEDIA_REPORTED":"MEDIA_COMMENT_REPORTED",-0.5,null,target));pointUpdates.publishAfterCommit(ownerId,owner.getPoints());db.update("UPDATE media_reports SET points_deducted=0.5 WHERE media_asset_id=? AND comment_id <=> ? AND reporter_id=?",id,commentId,actor.getId());}}if(total>=10){if(commentId==null)db.update("UPDATE media_assets SET status='DEACTIVATED' WHERE id=?",id);else db.update("UPDATE media_comments SET status='PERMANENTLY_DEACTIVATED' WHERE id=?",commentId);}else if(hour>=5){if(commentId==null)db.update("UPDATE media_assets SET status='HIDDEN',points_frozen=TRUE WHERE id=?",id);else db.update("UPDATE media_comments SET status='TEMPORARILY_HIDDEN',points_frozen=TRUE WHERE id=?",commentId);}audit.save(new AuditEvent(actor,"MEDIA_REPORTED",commentId==null?"MEDIA_ITEM":"MEDIA_COMMENT",Long.toString(target),"{}"));return Map.of("reported",true,"reportCount",total);}

    private long viewerId(){try{return access.requireUser(null,false).getId();}catch(ResponseStatusException ex){if(ex.getStatusCode()==HttpStatus.UNAUTHORIZED)return 0L;throw ex;}}
    private Map<String,Object> actionable(long id){Map<String,Object> result=item(id,viewerId());if(!"READY".equals(result.get("status"))||Set.of("HIDDEN","DEACTIVATED","DELETED").contains(result.get("status")))throw notFound();return result;}
    private void reward(User actor,Map<String,Object> item,String reason,double delta,long target){if(Boolean.TRUE.equals(item.get("pointsFrozen")))return;Long ownerId=((Number)item.get("ownerId")).longValue();User owner=users.findById(ownerId).orElseThrow();owner.addPoints(delta);points.save(new PointTransaction(actor,owner,null,reason,delta,null,target));pointUpdates.publishAfterCommit(ownerId,owner.getPoints());}
    private Map<String,Object> item(long id,long viewer){Map<String,Object> result=db.query("SELECT a.id,a.media_type type,a.status,a.storage_key,a.original_filename title,a.external_url,a.poster_key,a.width,a.height,a.duration_seconds,a.size_bytes,a.bitrate_kbps,a.like_count,a.report_count,a.share_count,a.comment_count,a.points_frozen,a.owner_user_id ownerId,u.name ownerName,u.avatar_url ownerAvatarUrl,a.created_at createdAt,(SELECT COUNT(*) FROM media_likes l WHERE l.media_asset_id=a.id AND l.user_id=?) liked,(SELECT COUNT(*) FROM media_shares s WHERE s.media_asset_id=a.id AND s.user_id=?) shared FROM media_assets a JOIN users u ON u.id=a.owner_user_id WHERE a.id=?",rs->{if(!rs.next())return null;Map<String,Object> m=new LinkedHashMap<>();m.put("id",rs.getLong("id"));m.put("type",rs.getString("type"));m.put("status",rs.getString("status"));m.put("title",rs.getString("title"));m.put("url",rs.getString("external_url")!=null?rs.getString("external_url"):"/api/v1/media/files/"+rs.getString("storage_key"));
        m.put("externalUrl",rs.getString("external_url"));m.put("posterUrl",rs.getString("poster_key")==null?null:"/api/v1/media/files/"+rs.getString("poster_key"));for(String k:List.of("width","height","duration_seconds","size_bytes","bitrate_kbps","like_count","report_count","share_count","comment_count","ownerId","ownerName","ownerAvatarUrl","liked","shared","points_frozen","createdAt")){Object value=rs.getObject(k);String out=switch(k){case "duration_seconds"->"durationSeconds";case "size_bytes"->"sizeBytes";case "bitrate_kbps"->"bitrateKbps";case "like_count"->"likeCount";case "report_count"->"reportCount";case "share_count"->"shareCount";case "comment_count"->"commentCount";case "points_frozen"->"pointsFrozen";default->k;};if("createdAt".equals(k))value=rs.getTimestamp(k).toInstant();m.put(out,value);}m.put("liked",((Number)m.get("liked")).intValue()>0);m.put("shared",((Number)m.get("shared")).intValue()>0);return m;},viewer,viewer,id);if(result==null)throw notFound();return result;}
    private String clean(String s){return Jsoup.clean(s==null?"":s,Safelist.none()).trim();}private ResponseStatusException bad(String s){return new ResponseStatusException(HttpStatus.BAD_REQUEST,s);}private ResponseStatusException conflict(String s){return new ResponseStatusException(HttpStatus.CONFLICT,s);}private ResponseStatusException forbidden(String s){return new ResponseStatusException(HttpStatus.FORBIDDEN,s);}private ResponseStatusException notFound(){return new ResponseStatusException(HttpStatus.NOT_FOUND,"Media not found");}
    public record CommentInput(String body){} public record ReportInput(String reasonCode,String details){} public record AudioLinkInput(String title,String url){}
}
