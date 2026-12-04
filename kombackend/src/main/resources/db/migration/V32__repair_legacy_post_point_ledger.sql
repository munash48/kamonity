DELETE FROM point_transactions WHERE reason='LEGACY_POST_POINTS';
INSERT INTO point_transactions(actor_user_id,recipient_user_id,post_id,reason,points,created_at)
SELECT NULL,p.author_user_id,p.id,'LEGACY_POST_POINTS',p.points,p.created_at
FROM posts p
WHERE p.author_user_id IS NOT NULL AND p.points<>0;
UPDATE users u
SET u.points=COALESCE((SELECT SUM(pt.points) FROM point_transactions pt WHERE pt.recipient_user_id=u.id),0);
