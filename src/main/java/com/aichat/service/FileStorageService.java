package com.aichat.service;

import com.mongodb.client.gridfs.GridFSBucket;
import com.mongodb.client.gridfs.GridFSDownloadStream;
import com.mongodb.client.gridfs.model.GridFSFile;
import com.mongodb.client.gridfs.model.GridFSUploadOptions;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);

    private final GridFSBucket gridFSBucket;
    private final GridFsTemplate gridFsTemplate;

    public FileStorageService(GridFSBucket gridFSBucket, GridFsTemplate gridFsTemplate) {
        this.gridFSBucket = gridFSBucket;
        this.gridFsTemplate = gridFsTemplate;
    }

    // ✅ Upload a MultipartFile (from REST endpoint) → returns GridFS fileId
    public String storeFile(MultipartFile file) throws IOException {
        GridFSUploadOptions options = new GridFSUploadOptions()
                .metadata(new Document("contentType", file.getContentType())
                        .append("originalName", file.getOriginalFilename()));

        try (InputStream inputStream = file.getInputStream()) {
            ObjectId fileId = gridFSBucket.uploadFromStream(
                    file.getOriginalFilename(), inputStream, options
            );
            log.info("Stored file '{}' with GridFS id: {}", file.getOriginalFilename(), fileId);
            return fileId.toString();
        }
    }

    // ✅ Upload raw bytes (from WebSocket base64 messages) → returns GridFS fileId
    public String storeBytes(byte[] data, String fileName, String contentType) throws IOException {
        GridFSUploadOptions options = new GridFSUploadOptions()
                .metadata(new Document("contentType", contentType)
                        .append("originalName", fileName));

        try (InputStream inputStream = new java.io.ByteArrayInputStream(data)) {
            ObjectId fileId = gridFSBucket.uploadFromStream(fileName, inputStream, options);
            log.info("Stored bytes for file '{}' with GridFS id: {}", fileName, fileId);
            return fileId.toString();
        }
    }

    // ✅ Download file bytes by fileId
    public byte[] getFile(String fileId) throws IOException {
        try (GridFSDownloadStream downloadStream =
                     gridFSBucket.openDownloadStream(new ObjectId(fileId));
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = downloadStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }
            return outputStream.toByteArray();
        } catch (Exception e) {
            log.error("Failed to retrieve file with id: {}", fileId, e);
            throw new IOException("File not found: " + fileId, e);
        }
    }

    // ✅ Get content type of stored file
    public String getContentType(String fileId) {
        GridFSFile file = gridFsTemplate.findOne(
                new Query(Criteria.where("_id").is(new ObjectId(fileId)))
        );
        if (file != null && file.getMetadata() != null) {
            return file.getMetadata().getString("contentType");
        }
        return "application/octet-stream";
    }

    // ✅ Delete file from GridFS
    public void deleteFile(String fileId) {
        try {
            gridFSBucket.delete(new ObjectId(fileId));
            log.info("Deleted GridFS file: {}", fileId);
        } catch (Exception e) {
            log.warn("Could not delete GridFS file {}: {}", fileId, e.getMessage());
        }
    }
}
