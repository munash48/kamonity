package com.kamonity.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="advert_clicks",indexes=@Index(name="idx_advert_click_advert_time",columnList="advert_id,clicked_at"))
public class AdvertClick {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="advert_id",nullable=false) private Advert advert;
    @Column(name="visitor_key",nullable=false,length=64) private String visitorKey;
    @Column(name="clicked_at",nullable=false,updatable=false) private LocalDateTime clickedAt=LocalDateTime.now();
    protected AdvertClick(){}
    public AdvertClick(Advert advert,String visitorKey){this.advert=advert;this.visitorKey=visitorKey;}
}
