package com.kamonity.model;
import jakarta.persistence.*;import java.time.Instant;
@Entity @Table(name="media_assets",indexes=@Index(name="idx_media_owner_status",columnList="owner_user_id,status,created_at"))
public class MediaAsset{
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="owner_user_id",nullable=false) private User owner;
 @Column(name="media_type",nullable=false,length=16) private String mediaType;
 @Column(name="storage_key",nullable=false,unique=true) private String storageKey;
 @Column(name="poster_key") private String posterKey;
 @Column(name="external_url",length=2000) private String externalUrl;
 @Column(name="original_filename",nullable=false) private String originalFilename;
 @Column(name="content_type",nullable=false) private String contentType;
 private Integer width;private Integer height;
 @Column(name="duration_seconds",columnDefinition="DECIMAL(8,3)") private Double durationSeconds;
 @Column(nullable=false,length=16) private String status;
 @Column(name="failure_reason",length=500) private String failureReason;
 @Column(name="size_bytes",nullable=false) private long sizeBytes;
 @Column(name="content_hash",length=64,columnDefinition="CHAR(64)") private String contentHash;
 @Column(name="bitrate_kbps") private Integer bitrateKbps;
 @Column(name="like_count",nullable=false) private int likeCount;
 @Column(name="report_count",nullable=false) private int reportCount;
 @Column(name="share_count",nullable=false) private int shareCount;
 @Column(name="comment_count",nullable=false) private int commentCount;
 @Column(name="points_frozen",nullable=false) private boolean pointsFrozen;
 @Column(name="deleted_at") private Instant deletedAt;
 @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt=Instant.now();
 @Column(name="updated_at",nullable=false) private Instant updatedAt=Instant.now();
 protected MediaAsset(){}
 public MediaAsset(User owner,String type,String key,String original,String mime,String status){this.owner=owner;mediaType=type;storageKey=key;originalFilename=original;contentType=mime;this.status=status;}
 public Long getId(){return id;}public User getOwner(){return owner;}public String getMediaType(){return mediaType;}public String getStorageKey(){return storageKey;}public String getPosterKey(){return posterKey;}public String getExternalUrl(){return externalUrl;}public void setExternalUrl(String url){externalUrl=url;}public String getOriginalFilename(){return originalFilename;}public String getContentType(){return contentType;}public Integer getWidth(){return width;}public Integer getHeight(){return height;}public Double getDurationSeconds(){return durationSeconds;}public String getStatus(){return status;}public String getFailureReason(){return failureReason;}public Instant getCreatedAt(){return createdAt;}public long getSizeBytes(){return sizeBytes;}public String getContentHash(){return contentHash;}public Integer getBitrateKbps(){return bitrateKbps;}public int getLikeCount(){return likeCount;}public int getReportCount(){return reportCount;}public int getShareCount(){return shareCount;}public int getCommentCount(){return commentCount;}public boolean isPointsFrozen(){return pointsFrozen;}public Instant getDeletedAt(){return deletedAt;}public void setUploadMetadata(long size,String hash){sizeBytes=size;contentHash=hash;}public void setBitrateKbps(Integer value){bitrateKbps=value;}public void setProcessedSize(long size){sizeBytes=size;}
 public void complete(String key,String poster,Integer w,Integer h,Double duration){storageKey=key;posterKey=poster;width=w;height=h;durationSeconds=duration;status="READY";updatedAt=Instant.now();}
 public void fail(String reason){status="FAILED";failureReason=reason==null?"Media processing failed":reason.substring(0,Math.min(490,reason.length()));updatedAt=Instant.now();}
}
