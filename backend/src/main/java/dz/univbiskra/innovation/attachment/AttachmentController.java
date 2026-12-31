package dz.univbiskra.innovation.attachment;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.springframework.core.io.InputStreamResource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import dz.univbiskra.innovation.auth.UserPrincipal;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/api/v1")
public class AttachmentController {

	private final AttachmentService attachments;

	public AttachmentController(AttachmentService attachments) {
		this.attachments = attachments;
	}

	@PostMapping(
			path = "/{resourceType:projects|patents|startups}/{id}/attachments",
			consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	public AttachmentResponse upload(
			@PathVariable String resourceType,
			@PathVariable UUID id,
			@RequestPart("file") @NotNull MultipartFile file,
			@AuthenticationPrincipal UserPrincipal actor) {
		return attachments.upload(resourceType, id, file, actor);
	}

	@GetMapping("/files/{id}/download")
	public ResponseEntity<InputStreamResource> download(
			@PathVariable UUID id,
			@AuthenticationPrincipal UserPrincipal actor) {
		AttachmentService.DownloadableAttachment download = attachments.download(id, actor);
		AttachmentDocument metadata = download.metadata();
		ContentDisposition disposition = ContentDisposition.attachment()
				.filename(metadata.originalFilename(), StandardCharsets.UTF_8)
				.build();
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(metadata.contentType()))
				.contentLength(metadata.fileSize())
				.cacheControl(CacheControl.noStore())
				.header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
				.header("X-Content-Type-Options", "nosniff")
				.body(new InputStreamResource(download.content()));
	}

	@DeleteMapping("/files/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(
			@PathVariable UUID id,
			@AuthenticationPrincipal UserPrincipal actor) {
		attachments.delete(id, actor);
	}
}
