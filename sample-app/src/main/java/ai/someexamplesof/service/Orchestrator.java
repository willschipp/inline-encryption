package ai.someexamplesof.service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import software.amazon.awssdk.regions.Region;

@Service
public class Orchestrator {

    private static final String IMG_FILE = "/files/base64_meme.jpg";
    private static final Log logger = LogFactory.getLog(Orchestrator.class);

    Region region = Region.US_EAST_1; //default region for testing
    
    @Value("${s3.bucketname:testbucket}")
    String bucketName;

    @Value("${encryption.key:}")
    String encryptionKey;

    @Autowired
    S3Uploader s3Uploader;

    public void execute() throws Exception {
        SecretKey secretKey;

        //get the key
        if (encryptionKey == null || encryptionKey.length() <= 0) {
            secretKey = FileStreamEncryption.generateAESKey();
            encryptionKey = FileStreamEncryption.secretKeyToString(secretKey);
            logger.info(encryptionKey);
        } else {
            secretKey = FileStreamEncryption.stringToSecretKey(encryptionKey);
            logger.info(encryptionKey);
        } //end if
        //get the file
        InputStream inputStream = this.getClass().getResourceAsStream(IMG_FILE);
        //encrypt a file
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        try (InputStream encryptedStream = FileStreamEncryption.encryptFileInputStream(inputStream, secretKey)) {
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = encryptedStream.read(buffer)) != -1) {
                byteArrayOutputStream.write(buffer,0,bytesRead);
            }
        };
        byte[] encryptedBytes = byteArrayOutputStream.toByteArray();
        int contentLength = encryptedBytes.length;
        InputStream uploadStream = new ByteArrayInputStream(encryptedBytes);
        //create a key
        String fileKey = UUID.randomUUID().toString();
        logger.info(fileKey);
        //send through s3                
        s3Uploader.uploadFileStreamToNewBucket(region, bucketName, fileKey, uploadStream, contentLength);
        //validate the file is in the s3 bucket
        boolean exists = s3Uploader.doesFileExist(region, bucketName, fileKey);
        if (!exists) {
            //got a problem
            throw new IllegalArgumentException("fileKey " + fileKey + " doesn't exist");
        } //end if
        //retrieve the file and decrypt it
        InputStream downloadStream = s3Uploader.downloadFileStream(region, bucketName, fileKey);
        try (InputStream decryptedStream = FileStreamEncryption.decryptBase64Stream(downloadStream, secretKey);
            OutputStream fileOut = new FileOutputStream("./decrypted.jpg")) {
                decryptedStream.transferTo(fileOut);
        }

    }
}
