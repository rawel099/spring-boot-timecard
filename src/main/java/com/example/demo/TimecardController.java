package com.example.demo;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class TimecardController {

    private final TimecardService timecardService;

    public TimecardController(TimecardService timecardService) {
        this.timecardService = timecardService;
    }

    @GetMapping("/timecard")
    public String index(Model model) {
        model.addAttribute("timecardForm", new TimecardForm());
        return "timecard";
    }

    @PostMapping("/timecard")
    public String calculate(@Validated @ModelAttribute TimecardForm form, BindingResult bindingResult, Model model) {
        if (bindingResult.hasErrors()) {
            return "timecard";
        }
        try {
            TimecardResult result = timecardService.calculate(
                form.getClockIn(), form.getClockOut(), form.getBreakMinutes()
            );
            model.addAttribute("result", result);
        } catch (IllegalArgumentException e) {
            model.addAttribute("errorMessage", e.getMessage());
        }
        return "timecard";
    }
}
