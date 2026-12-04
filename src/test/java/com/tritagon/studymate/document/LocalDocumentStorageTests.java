package com.tritagon.studymate.document;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

class LocalDocumentStorageTests {

	@TempDir
	Path storageRoot;

	@Test
	void interruptedUploadDoesNotLeavePartiallyCopiedFile() throws IOException {
		LocalDocumentStorage storage = new LocalDocumentStorage(storageRoot.toString());
		MockMultipartFile file = new MockMultipartFile("file", "partial.pdf", "application/pdf", new byte[0]) {
			@Override
			public InputStream getInputStream() {
				return new InputStream() {
					private boolean firstRead = true;

					@Override
					public int read(byte[] bytes, int offset, int length) throws IOException {
						if (!firstRead) throw new IOException("Upload stream interrupted");
						firstRead = false;
						bytes[offset] = 42;
						return 1;
					}

					@Override
					public int read() throws IOException {
						throw new IOException("Upload stream interrupted");
					}
				};
			}
		};

		assertThatThrownBy(() -> storage.store(21L, file))
				.isInstanceOf(ResponseStatusException.class)
				.hasMessageContaining("Could not store the uploaded document");
		try (var paths = Files.walk(storageRoot)) {
			assertThat(paths.filter(Files::isRegularFile)).isEmpty();
		}
	}
}
