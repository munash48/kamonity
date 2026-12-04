package com.kamonity.controller;

import com.kamonity.config.WriteAccess;
import com.kamonity.model.User;
import com.kamonity.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.HexFormat;

@RestController
@RequestMapping("/api/v1/users")
public class ProfilePhotoController {
 private final UserRepository users; private final WriteAccess access;
 @Value("${profile-photo.storage-dir:./data/profile-photos}") private String storage;
 public ProfilePhotoController(UserRepository users,WriteAccess access){this.users=users;this.access=access;}
 @PostMapping(value="/me/avatar",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
 public AvatarResponse upload(@RequestParam("file") MultipartFile file){User actor=access.requireUser(null,true);if(file.isEmpty()||file.getSize()>2L*1024*1024)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Avatar must be an image no larger than 2 MB.");try{byte[] source=file.getBytes();BufferedImage input=ImageIO.read(new ByteArrayInputStream(source));if(input==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid avatar image.");double scale=Math.min(1d,512d/Math.max(input.getWidth(),input.getHeight()));int width=Math.max(1,(int)Math.round(input.getWidth()*scale)),height=Math.max(1,(int)Math.round(input.getHeight()*scale));BufferedImage output=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);Graphics2D graphics=output.createGraphics();graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);graphics.setColor(Color.WHITE);graphics.fillRect(0,0,width,height);graphics.drawImage(input,0,0,width,height,null);graphics.dispose();Path root=Path.of(storage).toAbsolutePath().normalize();Files.createDirectories(root);String key="avatar-"+actor.getId()+".jpg";if(!ImageIO.write(output,"jpg",root.resolve(key).toFile()))throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,"JPEG encoder unavailable.");actor.setAvatarUrl("/api/v1/users/"+actor.getId()+"/avatar");users.save(actor);return new AvatarResponse(actor.getAvatarUrl());}catch(ResponseStatusException ex){throw ex;}catch(Exception ex){throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,"Could not store profile photo.");}}
 @GetMapping(value="/{userId}/avatar",produces=MediaType.IMAGE_JPEG_VALUE)
 public ResponseEntity<byte[]> get(@PathVariable Long userId){User user=users.findById(userId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));String url=user.getAvatarUrl();if(url==null||!url.equals("/api/v1/users/"+userId+"/avatar"))throw new ResponseStatusException(HttpStatus.NOT_FOUND);try{Path root=Path.of(storage).toAbsolutePath().normalize();Path path=root.resolve("avatar-"+userId+".jpg").normalize();if(!path.startsWith(root)||!Files.exists(path))throw new ResponseStatusException(HttpStatus.NOT_FOUND);return ResponseEntity.ok().cacheControl(CacheControl.noCache()).contentType(MediaType.IMAGE_JPEG).body(Files.readAllBytes(path));}catch(ResponseStatusException ex){throw ex;}catch(Exception ex){throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,"Could not read profile photo.");}}
 public record AvatarResponse(String avatarUrl){}
}
