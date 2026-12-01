package com.istock.system;

import com.istock.system.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class GlobalExceptionHandlerTests {
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new ErrorController())
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @RestController
    static class ErrorController {
        @GetMapping("/status") void status() { throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Not found."); }
        @GetMapping("/status-default") void statusDefault() { throw new ResponseStatusException(HttpStatus.BAD_REQUEST); }
        @GetMapping("/locking") void locking() { throw new OptimisticLockingFailureException("conflict"); }
        @GetMapping("/integrity") void integrity() { throw new DataIntegrityViolationException("conflict"); }
    }

    @Test
    void preservesStatusExceptionResponses() throws Exception {
        mvc.perform(get("/status")).andExpect(status().isNotFound())
                .andExpect(content().json("{\"message\":\"Not found.\"}", true));
        mvc.perform(get("/status-default")).andExpect(status().isBadRequest())
                .andExpect(content().json("{\"message\":\"The operation could not be completed.\"}", true));
    }

    @Test
    void preservesConflictResponses() throws Exception {
        mvc.perform(get("/locking")).andExpect(status().isConflict())
                .andExpect(content().json("{\"message\":\"Stock was changed by another operation. Refresh the data and try again.\"}", true));
        mvc.perform(get("/integrity")).andExpect(status().isConflict())
                .andExpect(content().json("{\"message\":\"The record already exists or is linked to stock movements. Check the data or deactivate the user.\"}", true));
    }
}
