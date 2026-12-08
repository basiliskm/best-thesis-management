package gr.aueb.cf.hireflow.service;

import org.springframework.core.io.Resource;

public record CvDownload(String fileName, long sizeBytes, Resource content) {
}
