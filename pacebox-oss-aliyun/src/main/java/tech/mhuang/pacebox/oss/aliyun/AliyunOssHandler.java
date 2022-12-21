package tech.mhuang.pacebox.oss.aliyun;


import com.aliyun.oss.ClientBuilderConfiguration;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.model.OSSObject;
import com.aliyun.oss.model.PutObjectResult;
import tech.mhuang.pacebox.core.file.FileUtil;
import tech.mhuang.pacebox.core.io.IOUtil;
import tech.mhuang.pacebox.oss.BaseOssHandler;
import tech.mhuang.pacebox.oss.OssFieldProperties;
import tech.mhuang.pacebox.oss.domain.OssDeleteRequest;
import tech.mhuang.pacebox.oss.domain.OssDeleteResult;
import tech.mhuang.pacebox.oss.domain.OssDownloadRequest;
import tech.mhuang.pacebox.oss.domain.OssDownloadResult;
import tech.mhuang.pacebox.oss.domain.OssStorageType;
import tech.mhuang.pacebox.oss.domain.OssUploadRequest;
import tech.mhuang.pacebox.oss.domain.OssUploadResult;

import java.io.ByteArrayInputStream;
import java.io.File;

/**
 * 阿里云oss
 *
 * @author mhuang
 * @since 1.0.0
 */
public class AliyunOssHandler implements BaseOssHandler {

    private OssFieldProperties properties;

    @Override
    public void setProperties(OssFieldProperties properties) {
        this.properties = properties;
    }

    private OSS getClient() {
        OSS ossClient;
        if (properties.isUseProxy()) {
            ClientBuilderConfiguration cfg = new ClientBuilderConfiguration();
            cfg.setProxyHost(properties.getProxyHost());
            cfg.setProxyPort(properties.getProxyPort());
            ossClient = new OSSClientBuilder().build(properties.getRegion(), properties.getAccessKey(), properties.getAccessSecret(),
                    cfg);
        } else {
            ossClient = new OSSClientBuilder().build(properties.getRegion(), properties.getAccessKey(), properties.getAccessSecret());
        }
        return ossClient;
    }

    @Override
    public OssUploadResult upload(OssUploadRequest request) {
        OssUploadResult result = new OssUploadResult();
        OSS ossClient = getClient();
        try {
            PutObjectResult putObjectResult = null;

            if (request.getStorageType() == OssStorageType.LOCAL) {
                putObjectResult = ossClient.putObject(request.getBucketName(), request.getKey(), FileUtil.openInputStream(new File(request.getLocalUrl())));
            } else if (request.getStorageType() == OssStorageType.BYTE) {
                putObjectResult = ossClient.putObject(request.getBucketName(), request.getKey(), new ByteArrayInputStream(request.getByteArray()));
            } else if (request.getStorageType() == OssStorageType.STREAM) {
                putObjectResult = ossClient.putObject(request.getBucketName(), request.getKey(), request.getInStream());
            } else if (request.getStorageType() == OssStorageType.FILE) {
                putObjectResult = ossClient.putObject(request.getBucketName(), request.getKey(), request.getFile());
            }
            assert putObjectResult != null;
            result.setRequestId(putObjectResult.getRequestId());
            result.setEtag(putObjectResult.getETag());
            result.setSuccess(true);
        } catch (Exception e) {
            result.setThrowable(e);
            result.setMessage(e.getMessage());
        } finally {
            ossClient.shutdown();
        }
        result.setExtendParam(request.getExtendParam());
        return result;
    }

    @Override
    public OssDownloadResult download(OssDownloadRequest request) {
        OssDownloadResult result = new OssDownloadResult();
        OSS ossClient = getClient();
        try {
            OSSObject ossResult = ossClient.getObject(request.getBucketName(), request.getKey());
            result.setByteArray(IOUtil.toByteArray(ossResult.getObjectContent()));
            result.setSuccess(ossResult.getResponse().isSuccessful());
            result.setMessage(ossResult.getResponse().getErrorResponseAsString());
        } catch (Exception e) {
            result.setSuccess(false);
            result.setThrowable(e);
            result.setMessage(e.getMessage());
        } finally {
            ossClient.shutdown();
        }
        result.setExtendParam(request.getExtendParam());
        return result;
    }

    @Override
    public OssDeleteResult delete(OssDeleteRequest request) {
        OssDeleteResult result = new OssDeleteResult();
        OSS ossClient = getClient();
        try {
            ossClient.deleteObject(request.getBucketName(), request.getKey());
            result.setSuccess(true);
        } catch (Exception e) {
            result.setMessage(e.getMessage());
            result.setThrowable(e);
        } finally {
            ossClient.shutdown();
        }
        result.setExtendParam(request.getExtendParam());
        return result;
    }
}
