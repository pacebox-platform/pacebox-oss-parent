package tech.mhuang.pacebox.oss;

import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.BasicCOSCredentials;
import com.qcloud.cos.auth.COSCredentials;
import com.qcloud.cos.model.COSObject;
import com.qcloud.cos.model.GetObjectRequest;
import com.qcloud.cos.model.PutObjectResult;
import com.qcloud.cos.region.Region;
import tech.mhuang.pacebox.core.file.FileUtil;
import tech.mhuang.pacebox.core.id.SnowflakeIdeable;
import tech.mhuang.pacebox.core.io.IOUtil;
import tech.mhuang.pacebox.oss.domain.OssDeleteRequest;
import tech.mhuang.pacebox.oss.domain.OssDeleteResult;
import tech.mhuang.pacebox.oss.domain.OssDownloadRequest;
import tech.mhuang.pacebox.oss.domain.OssDownloadResult;
import tech.mhuang.pacebox.oss.domain.OssStorageType;
import tech.mhuang.pacebox.oss.domain.OssUploadRequest;
import tech.mhuang.pacebox.oss.domain.OssUploadResult;

import java.io.File;

/**
 * 腾讯云COS
 *
 * @author mhuang
 * @since 1.0.0
 */
public class TencentCosHandler implements BaseOssHandler {

    private OssFieldProperties properties;

    private COSClient getClient() {
        COSCredentials cred = new BasicCOSCredentials(properties.getAccessKey(), properties.getAccessSecret());
        Region region = new Region(properties.getRegion());
        ClientConfig clientConfig = new ClientConfig(region);
        if (properties.isUseProxy()) {
            clientConfig.setHttpProxyIp(properties.getProxyHost());
            clientConfig.setHttpProxyPort(properties.getProxyPort());
        }
        return new COSClient(cred, clientConfig);
    }

    @Override
    public void setProperties(OssFieldProperties properties) {
        this.properties = properties;
    }

    @Override
    public OssUploadResult upload(OssUploadRequest request) {
        OssUploadResult result = new OssUploadResult();
        COSClient cosClient = getClient();
        try {
            PutObjectResult putObjectResult = null;
            //本地上传
            if (request.getStorageType() == OssStorageType.LOCAL) {
                putObjectResult = cosClient.putObject(request.getBucketName(), request.getFileName(), new File(request.getLocalUrl()));
            } else if (request.getStorageType() == OssStorageType.BYTE) {
                File file = File.createTempFile(new SnowflakeIdeable().generateId(), ".jpg");
                FileUtil.writeByteArrayToFile(file, request.getByteArray());
                putObjectResult = cosClient.putObject(request.getBucketName(), request.getFileName(), file);
                file.delete();
            } else if (request.getStorageType() == OssStorageType.STREAM) {
                File file = File.createTempFile(new SnowflakeIdeable().generateId(), request.getFileName().substring(request.getFileName().lastIndexOf(".")));
                FileUtil.writeByteArrayToFile(file, IOUtil.toByteArray(request.getInStream()));
                putObjectResult = cosClient.putObject(request.getBucketName(), request.getFileName(), file);
                file.delete();
            } else if (request.getStorageType() == OssStorageType.FILE) {
                putObjectResult = cosClient.putObject(request.getBucketName(), request.getFileName(), request.getFile());
            }
            assert putObjectResult != null;
            result.setRequestId(putObjectResult.getRequestId());
            result.setEtag(putObjectResult.getETag());
            result.setSuccess(true);
        } catch (Exception e) {
            result.setMessage(e.getMessage());
            result.setThrowable(e);
        } finally {
            cosClient.shutdown();
        }
        result.setExtendParam(request.getExtendParam());
        return result;
    }

    @Override
    public OssDownloadResult download(OssDownloadRequest request) {
        OssDownloadResult result = new OssDownloadResult();
        COSClient cosClient = getClient();
        try {
            GetObjectRequest getObjectRequest = new GetObjectRequest(request.getBucketName(), request.getKey());
            COSObject cosObject = cosClient.getObject(getObjectRequest);
            result.setSuccess(true);
            result.setByteArray(IOUtil.toByteArray(cosObject.getObjectContent()));
        } catch (Exception e) {
            result.setSuccess(false);
            result.setThrowable(e);
            result.setMessage(e.getMessage());
        } finally {
            cosClient.shutdown();
        }
        return result;
    }

    @Override
    public OssDeleteResult delete(OssDeleteRequest request) {
        OssDeleteResult result = new OssDeleteResult();
        COSClient cosClient = getClient();
        try {
            cosClient.deleteObject(request.getBucketName(), request.getKey());
        } catch (Exception e) {
            result.setSuccess(false);
            result.setThrowable(e);
            result.setMessage(e.getMessage());
        } finally {
            cosClient.shutdown();
        }
        return result;
    }
}
