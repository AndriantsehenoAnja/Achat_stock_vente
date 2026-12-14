package itu.ecole.dev.web;

import itu.ecole.dev.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public String gererErreurMetier(BusinessException exception,
                                    HttpServletRequest request,
                                    RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("error", exception.getMessage());
        String uri = request.getRequestURI();
        if (uri != null && uri.startsWith("/consultations")) {
            return "redirect:/consultations";
        }
        if (uri != null && uri.startsWith("/approbations")) {
            return "redirect:/approbations";
        }
        if (uri != null && uri.startsWith("/factures")) {
            return "redirect:/factures";
        }
        if (uri != null && uri.startsWith("/paiements")) {
            return "redirect:/paiements";
        }
        if (uri != null && uri.startsWith("/retours")) {
            return "redirect:/retours";
        }
        if (uri != null && uri.startsWith("/avoirs")) {
            return "redirect:/avoirs";
        }
        return "redirect:/demandes-achat";
    }
}
