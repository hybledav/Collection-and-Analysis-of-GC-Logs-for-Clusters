package cz.cvut.fit.hybledav.S3;

import software.amazon.awssdk.services.s3.model.S3Object;

import java.util.*;

public interface StorageAdapter {
  Optional<String> getBlob(String key);
  Collection<S3Object> getItems(String prefix);
  boolean put(String objectPath, String inputStream);
  Map<String, Map<String, Map<String, Set<String>>>> dumpItems();
}
