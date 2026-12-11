package com.kamonity.controller;

import com.kamonity.config.WriteAccess;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import java.sql.PreparedStatement;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/spaces")
public class SpacesController {
    private final JdbcTemplate spaces;
    private final WriteAccess access;

    public SpacesController(@Qualifier("spacesJdbcTemplate") JdbcTemplate spaces, WriteAccess access) {
        this.spaces = spaces;
        this.access = access;
    }

    @GetMapping("/listings")
    public List<SpaceListing> listings(@RequestParam(defaultValue="") String q) {
        access.requireUser(null, false);
        String search="%"+q.trim().replace("%", "\\%").replace("_", "\\_")+"%";
        return spaces.query("SELECT id,owner_user_id,title,location,description,space_type,bedrooms,monthly_rent_ugx,status,created_at,updated_at FROM space_listings WHERE status='AVAILABLE' AND (title LIKE ? OR location LIKE ? OR description LIKE ?) ORDER BY created_at DESC LIMIT 100",
            (rs,row)->new SpaceListing(rs.getLong("id"),rs.getLong("owner_user_id"),rs.getString("title"),rs.getString("location"),rs.getString("description"),rs.getString("space_type"),rs.getInt("bedrooms"),rs.getLong("monthly_rent_ugx"),rs.getString("status"),rs.getTimestamp("created_at").toInstant(),rs.getTimestamp("updated_at").toInstant()),search,search,search);
    }

    @PostMapping("/listings")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public SpaceListing create(@Valid @RequestBody ListingInput input) {
        var user=access.requireUser(null,true);
        KeyHolder key=new GeneratedKeyHolder();
        spaces.update(connection->{PreparedStatement statement=connection.prepareStatement("INSERT INTO space_listings(owner_user_id,title,location,description,space_type,bedrooms,monthly_rent_ugx) VALUES(?,?,?,?,?,?,?)",new String[]{"id"});statement.setLong(1,user.getId());statement.setString(2,clean(input.title()));statement.setString(3,clean(input.location()));statement.setString(4,clean(input.description()));statement.setString(5,input.spaceType().toUpperCase(java.util.Locale.ROOT));statement.setInt(6,input.bedrooms());statement.setLong(7,input.monthlyRentUgx());return statement;},key);
        Number generated=key.getKey();if(generated==null)throw new IllegalStateException("Could not create space listing.");
        return listing(generated.longValue());
    }

    @PutMapping("/listings/{id}")
    @Transactional
    public SpaceListing update(@PathVariable long id,@Valid @RequestBody ListingInput input) {
        var user=access.requireUser(null,true);
        int count=spaces.update("UPDATE space_listings SET title=?,location=?,description=?,space_type=?,bedrooms=?,monthly_rent_ugx=? WHERE id=? AND owner_user_id=?",clean(input.title()),clean(input.location()),clean(input.description()),input.spaceType().toUpperCase(java.util.Locale.ROOT),input.bedrooms(),input.monthlyRentUgx(),id,user.getId());
        if(count==0)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Space listing not found.");
        return listing(id);
    }

    @DeleteMapping("/listings/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void delete(@PathVariable long id) {
        var user=access.requireUser(null,true);
        int count=spaces.update("DELETE FROM space_listings WHERE id=? AND owner_user_id=?",id,user.getId());
        if(count==0)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Space listing not found.");
    }

    private SpaceListing listing(long id) {
        return spaces.queryForObject("SELECT id,owner_user_id,title,location,description,space_type,bedrooms,monthly_rent_ugx,status,created_at,updated_at FROM space_listings WHERE id=?",
            (rs,row)->new SpaceListing(rs.getLong("id"),rs.getLong("owner_user_id"),rs.getString("title"),rs.getString("location"),rs.getString("description"),rs.getString("space_type"),rs.getInt("bedrooms"),rs.getLong("monthly_rent_ugx"),rs.getString("status"),rs.getTimestamp("created_at").toInstant(),rs.getTimestamp("updated_at").toInstant()),id);
    }

    private String clean(String value){return org.jsoup.Jsoup.clean(value.trim(),org.jsoup.safety.Safelist.none());}
    public record ListingInput(@NotBlank @Size(max=120) String title,@NotBlank @Size(max=180) String location,@NotBlank @Size(max=4000) String description,@NotBlank @Size(max=32) String spaceType,@Min(0) int bedrooms,@NotNull @Min(1) Long monthlyRentUgx){}
    public record SpaceListing(long id,long ownerUserId,String title,String location,String description,String spaceType,int bedrooms,long monthlyRentUgx,String status,Instant createdAt,Instant updatedAt){}
}
