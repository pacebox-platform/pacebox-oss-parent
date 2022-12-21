package tech.mhuang.pacebox.oss.bdyun;

import com.baidubce.auth.DefaultBceCredentials;
import com.baidubce.services.bos.BosClient;
import com.baidubce.services.bos.BosClientConfiguration;
import com.baidubce.services.bos.model.BosObject;
import com.baidubce.services.bos.model.PutObjectResponse;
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

import java.io.File;

/**
 * 百度云bos
 *
 * @author mhuang
 * @since 1.0.0
 */
public class BdyunBosHandler implements BaseOssHandler {

    private OssFieldProperties properties;

    @Override
    public void setProperties(OssFieldProperties properties) {
        this.properties = properties;
    }

    private BosClient getClient() {
        BosClientConfiguration config = new BosClientConfiguration();
        config.setCredentials(new DefaultBceCredentials(properties.getAccessKey(), properties.getAccessSecret()));
        config.setEndpoint(properties.getRegion());
        if (properties.isUseProxy()) {
            config.setProxyPort(properties.getProxyPort());
            config.setProxyHost(properties.getProxyHost());
        }
        return new BosClient(config);
    }

    @Override
    public OssUploadResult upload(OssUploadRequest request) {
        OssUploadResult result = new OssUploadResult();
        BosClient bosClient = getClient();
        try {
            PutObjectResponse putObjectResult = null;
            //本地上传
            if (request.getStorageType() == OssStorageType.LOCAL) {
                putObjectResult = bosClient.putObject(request.getBucketName(), request.getKey(), FileUtil.openInputStream(new File(request.getLocalUrl())));
            } else if (request.getStorageType() == OssStorageType.BYTE) {
                putObjectResult = bosClient.putObject(request.getBucketName(), request.getKey(), request.getByteArray());
            } else if (request.getStorageType() == OssStorageType.STREAM) {
                putObjectResult = bosClient.putObject(request.getBucketName(), request.getKey(), request.getInStream());
            } else if (request.getStorageType() == OssStorageType.FILE) {
                putObjectResult = bosClient.putObject(request.getBucketName(), request.getKey(), request.getFile());
            }
            assert putObjectResult != null;
            result.setEtag(putObjectResult.getETag());
            result.setSuccess(true);
        } catch (Exception e) {
            result.setThrowable(e);
            result.setMessage(e.getMessage());
        } finally {
            bosClient.shutdown();
        }
        result.setExtendParam(request.getExtendParam());
        return result;
    }

    @Override
    public OssDownloadResult download(OssDownloadRequest request) {
        OssDownloadResult result = new OssDownloadResult();
        BosClient bosClient = getClient();
        try {
            BosObject ossResult = bosClient.getObject(request.getBucketName(), request.getKey());
            result.setByteArray(IOUtil.toByteArray(ossResult.getObjectContent()));
            result.setSuccess(true);
        } catch (Exception e) {
            result.setSuccess(false);
            result.setThrowable(e);
            result.setMessage(e.getMessage());
        } finally {
            bosClient.shutdown();
        }
        result.setExtendParam(request.getExtendParam());
        return result;
    }

    @Override
    public OssDeleteResult delete(OssDeleteRequest request) {
        OssDeleteResult result = new OssDeleteResult();
        BosClient bosClient = getClient();
        try {
            bosClient.deleteObject(request.getBucketName(), request.getKey());
            result.setSuccess(true);
        } catch (Exception e) {
            result.setMessage(e.getMessage());
            result.setThrowable(e);
        } finally {
            bosClient.shutdown();
        }
        result.setExtendParam(request.getExtendParam());
        return result;
    }
}
