package dz.univbiskra.innovation.dashboard.api;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import dz.univbiskra.innovation.auth.UserPrincipal;
import dz.univbiskra.innovation.dashboard.DashboardResponse.Institution;
import dz.univbiskra.innovation.dashboard.DashboardResponse.Personal;
import dz.univbiskra.innovation.dashboard.DashboardService;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

	private final DashboardService dashboard;

	public DashboardController(DashboardService dashboard) {
		this.dashboard = dashboard;
	}

	@GetMapping("/me")
	public Personal personal(@AuthenticationPrincipal UserPrincipal actor) {
		return dashboard.personal(actor);
	}

	@GetMapping("/admin")
	@PreAuthorize("hasRole('ADMIN')")
	public Institution institution(@AuthenticationPrincipal UserPrincipal actor) {
		return dashboard.institution(actor);
	}
}
