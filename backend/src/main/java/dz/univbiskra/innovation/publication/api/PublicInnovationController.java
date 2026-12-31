package dz.univbiskra.innovation.publication.api;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import dz.univbiskra.innovation.publication.PublicInnovationService;

@RestController
@RequestMapping("/api/v1/public/innovations")
public class PublicInnovationController {

	private final PublicInnovationService innovations;

	public PublicInnovationController(PublicInnovationService innovations) {
		this.innovations = innovations;
	}

	@GetMapping
	public PublicInnovationPage list(
			@RequestParam(required = false) String type,
			@RequestParam(required = false) String domain,
			@RequestParam(required = false) String faculty,
			@RequestParam(required = false, name = "q") String query,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return innovations.list(type, domain, faculty, query, page, size);
	}

	@GetMapping("/{type}/{id}")
	public PublicInnovationSummary get(@PathVariable String type, @PathVariable UUID id) {
		return innovations.get(type, id);
	}
}
