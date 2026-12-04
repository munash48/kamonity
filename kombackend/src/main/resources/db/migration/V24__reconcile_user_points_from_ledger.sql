UPDATE users u
SET u.points = COALESCE((
  SELECT SUM(pt.points)
  FROM point_transactions pt
  WHERE pt.recipient_user_id = u.id
), 0);
