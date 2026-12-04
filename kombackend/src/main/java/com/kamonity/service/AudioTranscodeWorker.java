package com.kamonity.service;

import com.kamonity.model.MediaAsset;
import com.kamonity.repository.MediaAssetRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.file.*;
import java.util.regex.*;
import com.kamonity.repository.AuditEventRepository;

@Service
public class AudioTranscodeWorker {
 private final MediaAssetRepository media; private final AuditEventRepository audit;
 @Value("${media.storage-dir:./uploads}") private String storageDir;
 @Value("${media.ffmpeg:ffmpeg}") private String ffmpeg;
 public AudioTranscodeWorker(MediaAssetRepository media,AuditEventRepository audit){this.media=media;this.audit=audit;}
 @Async @Transactional public void transcode(Long id,String sourceKey){MediaAsset asset=media.findById(id).orElse(null);if(asset==null)return;Path root=Path.of(storageDir),source=root.resolve(sourceKey),output=root.resolve(java.util.UUID.randomUUID().toString().replace("-","")+".aac");try{Process p=new ProcessBuilder(ffmpeg,"-y","-i",source.toString(),"-vn","-ac","1","-b:a","64k","-map_metadata","-1","-map_chapters","-1",output.toString()).redirectErrorStream(true).start();String log=new String(p.getInputStream().readAllBytes());if(p.waitFor()!=0)throw new IllegalStateException(log);Matcher m=Pattern.compile("Duration: (\\d+):(\\d+):(\\d+(?:\\.\\d+)?)").matcher(log);double seconds=m.find()?Integer.parseInt(m.group(1))*3600d+Integer.parseInt(m.group(2))*60d+Double.parseDouble(m.group(3)):0;if(seconds>1800)throw new IllegalArgumentException("Podcast audio must be at most 30 minutes.");Files.deleteIfExists(source);asset.setBitrateKbps(64);asset.setProcessedSize(Files.size(output));asset.complete(output.getFileName().toString(),null,null,null,seconds);audit.save(new com.kamonity.model.AuditEvent(asset.getOwner(),"MEDIA_PROCESSING_READY","MEDIA_ITEM",id.toString(),"{}"));}catch(Exception ex){try{Files.deleteIfExists(output);Files.deleteIfExists(source);}catch(Exception ignored){}asset.fail(ex.getMessage());audit.save(new com.kamonity.model.AuditEvent(asset.getOwner(),"MEDIA_PROCESSING_FAILED","MEDIA_ITEM",id.toString(),"{}"));}}
}
