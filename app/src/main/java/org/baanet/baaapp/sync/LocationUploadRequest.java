package org.baanet.baaapp.sync;

import org.baanet.baaapp.data.LocationEntity;

public class LocationUploadRequest {

    public String localPostNo;
    public Integer legacyLocalPostNo;
    public Long serverPostNo;
    public boolean legacyUploaded;
    public boolean migrating;
    public String category;
    public String subCategory;
    public double latitude;
    public double longitude;
    public String timestamp;
    public String memo;
    public String photoUri;

    public static LocationUploadRequest fromEntity(LocationEntity entity) {
        LocationUploadRequest request = new LocationUploadRequest();
        request.localPostNo = entity.getLocalPostNo();
        request.legacyLocalPostNo = entity.getLegacyLocalPostNo();
        request.serverPostNo = entity.getServerPostNo();
        request.legacyUploaded = entity.isUploadFlg();
        request.migrating = !entity.isPostNoSynced() && entity.getLegacyLocalPostNo() != null;
        request.category = entity.getCategory();
        request.subCategory = entity.getSubCategory();
        request.latitude = entity.getLatitude();
        request.longitude = entity.getLongitude();
        request.timestamp = entity.getTimestamp();
        request.memo = entity.getMemo();
        request.photoUri = entity.getPhotoUri();
        return request;
    }
}
