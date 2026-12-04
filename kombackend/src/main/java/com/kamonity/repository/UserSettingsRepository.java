package com.kamonity.repository;
import com.kamonity.model.UserSettings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface UserSettingsRepository extends JpaRepository<UserSettings,Long>{
 boolean existsByUserIdAndMuteWalletRemindersTrue(Long userId);
 boolean existsByUserIdAndMuteDirectMessageNotificationsTrue(Long userId);
 @Modifying
 @Query(value="INSERT IGNORE INTO user_settings (user_id,mute_wallet_reminders,mute_direct_message_notifications,updated_at) VALUES (:userId,FALSE,FALSE,CURRENT_TIMESTAMP(6))",nativeQuery=true)
 int ensureExists(@Param("userId") Long userId);
}
