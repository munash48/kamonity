package com.kamonity.controller;

import com.kamonity.config.WriteAccess;
import com.kamonity.model.AuditEvent;
import com.kamonity.repository.AuditEventRepository;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/media-comments")
public class MediaCommentController {
 private final JdbcTemplate db; private final WriteAccess access; private final AuditEventRepository audit;
 public MediaCommentController(JdbcTemplate db,WriteAccess access,AuditEventRepository audit){this.db=db;this.access=access;this.audit=audit;}
 @DeleteMapping("/{commentId}") @Transactional public Map<String,Object> delete(@PathVariable long commentId){var actor=access.requireUser(null,true);var row=db.query("SELECT media_asset_id,author_id FROM media_comments WHERE id=? AND deleted_at IS NULL",rs->rs.next()?new long[]{rs.getLong(1),rs.getLong(2)}:null,commentId);if(row==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Comment not found");if(actor.getId()!=row[1])throw new ResponseStatusException(HttpStatus.FORBIDDEN,"COMMENT_AUTHOR_REQUIRED");db.update("UPDATE media_comments SET status='DELETED',deleted_at=CURRENT_TIMESTAMP(6) WHERE id=?",commentId);db.update("UPDATE media_assets SET comment_count=GREATEST(0,comment_count-1) WHERE id=?",row[0]);audit.save(new AuditEvent(actor,"MEDIA_COMMENT_DELETED","MEDIA_COMMENT",Long.toString(commentId),"{}"));return Map.of("deleted",true);}
}
