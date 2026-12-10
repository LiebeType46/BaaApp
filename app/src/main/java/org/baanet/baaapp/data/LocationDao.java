package org.baanet.baaapp.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface LocationDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(LocationEntity location);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<LocationEntity> locationList);

    @Insert
    void insertReceived(LocationEntity location);

    @Update
    void updateReceived(LocationEntity location);

    @Query("SELECT * FROM locations WHERE ownerPublicId = :owner AND serverPostNo = :serverPostNo LIMIT 1")
    LocationEntity findByServerPostNo(String owner, long serverPostNo);

    @Query("SELECT * FROM locations WHERE ownerPublicId = :owner AND legacyLocalPostNo = :legacyNo "
            + "AND serverPostNo IS NULL AND uploadFlg = 1 LIMIT 1")
    LocationEntity findSentLegacyPost(String owner, int legacyNo);

    @Query("UPDATE locations SET photoUri = :path, photoUploadFlg = 1, photoUploadRetryCount = 0, "
            + "lastPhotoUploadError = NULL WHERE ownerPublicId = :owner AND serverPostNo = :serverPostNo "
            + "AND uploadFlg = 1 AND photoUri IS :previousPath")
    int attachReceivedPhoto(String owner, long serverPostNo, String previousPath, String path);

    @Query("SELECT * FROM locations WHERE ownerPublicId = :ownerPublicId ORDER BY timestamp DESC")
    List<LocationEntity> getAllLocationsLatestFirstByOwner(String ownerPublicId);

    @Query("SELECT * FROM locations WHERE ownerPublicId IS NULL ORDER BY timestamp DESC")
    List<LocationEntity> getAllUnownedLocationsLatestFirst();

    @Query("DELETE FROM locations WHERE localPostNo = :localPostNo")
    void deleteByPostNo(String localPostNo);

    @Query("DELETE FROM locations")
    void deleteAll();

    @Query("SELECT * FROM locations WHERE ownerPublicId = :ownerPublicId AND timestamp >= :threshold")
    List<LocationEntity> getLocationsWithinTimeRangeByOwner(String ownerPublicId, String threshold);

    @Query("SELECT * FROM locations WHERE ownerPublicId IS NULL AND timestamp >= :threshold")
    List<LocationEntity> getUnownedLocationsWithinTimeRange(String threshold);

    @Query("SELECT * FROM locations WHERE ownerPublicId = :ownerPublicId AND uploadFlg = 0 ORDER BY timestamp ASC, legacyLocalPostNo ASC, localPostNo ASC")
    List<LocationEntity> getUnuploadedLocationsByOwner(String ownerPublicId);

    @Query("SELECT * FROM locations WHERE ownerPublicId IS NULL AND uploadFlg = 0 ORDER BY timestamp ASC, legacyLocalPostNo ASC, localPostNo ASC")
    List<LocationEntity> getUnownedUnuploadedLocations();

    @Query("SELECT * FROM locations WHERE ownerPublicId = :ownerPublicId AND (postNoSynced = 0 OR uploadFlg = 0 OR (serverPostNo IS NULL AND photoUri LIKE 'photos/%')) ORDER BY timestamp ASC, legacyLocalPostNo ASC, localPostNo ASC")
    List<LocationEntity> getLocationsNeedingServerSyncByOwner(String ownerPublicId);

    @Query("SELECT * FROM locations WHERE ownerPublicId IS NULL AND (postNoSynced = 0 OR uploadFlg = 0 OR (serverPostNo IS NULL AND photoUri LIKE 'photos/%')) ORDER BY timestamp ASC, legacyLocalPostNo ASC, localPostNo ASC")
    List<LocationEntity> getUnownedLocationsNeedingServerSync();

    @Query("UPDATE locations SET localPostNo = :canonicalPostNo, uploadFlg = 1, postNoSynced = 1, serverPostNo = :serverPostNo WHERE localPostNo = :requestedPostNo AND ownerPublicId = :ownerPublicId")
    int confirmPostNo(String requestedPostNo, String canonicalPostNo, long serverPostNo, String ownerPublicId);

    @Query("UPDATE locations SET photoUploadFlg = 1, photoUploadRetryCount = 0, lastPhotoUploadError = NULL WHERE localPostNo = :localPostNo")
    int markPhotoUploaded(String localPostNo);

    @Query("UPDATE locations SET photoUploadFlg = 0, photoUploadRetryCount = photoUploadRetryCount + 1, lastPhotoUploadError = :error WHERE localPostNo = :localPostNo")
    int markPhotoUploadFailed(String localPostNo, String error);

    @Query("SELECT * FROM locations WHERE ownerPublicId = :ownerPublicId AND uploadFlg = 1 AND photoUploadFlg = 0 AND serverPostNo IS NOT NULL AND photoUri LIKE 'photos/%' ORDER BY timestamp ASC, legacyLocalPostNo ASC, localPostNo ASC")
    List<LocationEntity> getPendingPhotoUploadsByOwner(String ownerPublicId);

    @Query("SELECT * FROM locations WHERE ownerPublicId IS NULL AND uploadFlg = 1 AND photoUploadFlg = 0 AND serverPostNo IS NOT NULL AND photoUri LIKE 'photos/%' ORDER BY timestamp ASC, legacyLocalPostNo ASC, localPostNo ASC")
    List<LocationEntity> getUnownedPendingPhotoUploads();

    @Query("SELECT * FROM locations WHERE ownerPublicId = :ownerPublicId ORDER BY timestamp DESC LIMIT :limit")
    List<LocationEntity> getLatestLocationsByOwner(String ownerPublicId, int limit);

    @Query("SELECT * FROM locations WHERE ownerPublicId IS NULL ORDER BY timestamp DESC LIMIT :limit")
    List<LocationEntity> getLatestUnownedLocations(int limit);

    @Query("SELECT * FROM locations WHERE localPostNo = :localPostNo AND ownerPublicId = :ownerPublicId LIMIT 1")
    LocationEntity findByPostNoAndOwner(String localPostNo, String ownerPublicId);

    @Query("SELECT * FROM locations WHERE localPostNo = :localPostNo AND ownerPublicId IS NULL LIMIT 1")
    LocationEntity findUnownedByPostNo(String localPostNo);

    @Query("UPDATE locations SET ownerPublicId = :ownerPublicId WHERE ownerPublicId IS NULL")
    int claimUnowned(String ownerPublicId);
}
