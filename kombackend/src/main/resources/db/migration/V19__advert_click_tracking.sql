UPDATE adverts
SET duration_days=30,
    expires_at=DATE_ADD(approved_at,INTERVAL 30 DAY)
WHERE status='APPROVED' AND active_flag=1 AND approved_at IS NOT NULL
  AND duration_days IS NULL AND expires_at IS NULL;

CREATE TABLE advert_clicks (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    advert_id BIGINT NOT NULL,
    visitor_key CHAR(64) NOT NULL,
    clicked_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_advert_click_advert FOREIGN KEY (advert_id) REFERENCES adverts(id),
    INDEX idx_advert_click_advert_time (advert_id,clicked_at),
    INDEX idx_advert_click_visitor_time (visitor_key,clicked_at)
);
