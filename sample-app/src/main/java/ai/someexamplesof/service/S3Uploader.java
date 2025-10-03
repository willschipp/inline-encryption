package ai.someexamplesof.service;

import java.io.InputStream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

@Service
public class S3Uploader {

    @Value("${s3.accessKey}")
    String accessKey;

    @Value("${s3.secretAccessKey}")
    String secretAccessKey;

    StaticCredentialsProvider staticCredentialsProvider;

    @PostConstruct
    void setupCredentials() {
        staticCredentialsProvider = StaticCredentialsProvider.create(AwsBasicCredentials.builder().accessKeyId(accessKey).secretAccessKey(secretAccessKey).build());
    }

    public void uploadFileStreamToNewBucket(Region region, String bucketName, String key, InputStream inputStream, long contentLength) {
       
        // Create the S3 client
        try (S3Client s3 = S3Client.builder()
                .region(region)
                .credentialsProvider(staticCredentialsProvider)
                .build()) {

            // Create the bucket
            CreateBucketRequest createBucketRequest = CreateBucketRequest.builder()
                    .bucket(bucketName)
                    .build();
            s3.createBucket(createBucketRequest);

            // Prepare the PutObject request with the input stream and content length
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();

            // Upload the file stream
            s3.putObject(putObjectRequest, RequestBody.fromInputStream(inputStream, contentLength));

            System.out.println("File uploaded to bucket: " + bucketName + " with key: " + key);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public InputStream downloadFileStream(Region region, String bucketName, String key) {
        S3Client s3 = S3Client.builder()
                .region(region)
                .credentialsProvider(staticCredentialsProvider)
                .build();

        try {
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();

            // Returns an InputStream to read the object content
            return s3.getObject(getObjectRequest);
        } catch (S3Exception e) {
            e.printStackTrace();
            throw e;
        }
    }

    public boolean doesFileExist(Region region, String bucketName, String key) {
        try (S3Client s3 = S3Client.builder()
                .region(region)
                .credentialsProvider(staticCredentialsProvider)
                .build()) {

            HeadObjectRequest headObjectRequest = HeadObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();

            s3.headObject(headObjectRequest);
            return true; // If no exception, the object exists
        } catch (NoSuchKeyException e) {
            return false; // Key doesn’t exist
        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                return false; // Object not found
            }
            throw e; // Other S3 exceptions we don’t want to swallow
        }
    }    

}
