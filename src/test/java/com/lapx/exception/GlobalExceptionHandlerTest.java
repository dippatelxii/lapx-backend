package com.lapx.exception;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Every kind of failure returns the ApiError JSON with the right status and a user-friendly message. */
class GlobalExceptionHandlerTest {

    enum Sort { PRICE_ASC }
    record Body(@Email String email) {}
    record Query(Integer minRam, Sort sort) {}

    @RestController
    static class TestController {
        @GetMapping("/item/{id}") String item(@PathVariable Long id) {
            if (id == 404) throw new ResourceNotFoundException("Laptop 404 not found");
            if (id == 400) throw new BadRequestException("Bad thing");
            if (id == 500) throw new IllegalStateException("secret internal detail");
            return "ok";
        }
        @GetMapping("/search") String search(@RequestParam String q) { return q; }
        @GetMapping("/list") String list(@ModelAttribute Query query) { return "ok"; }
        @PostMapping("/body") String body(@Valid @RequestBody Body b) { return "ok"; }
    }

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new TestController()).setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test void notFound() throws Exception {
        mvc.perform(get("/item/404")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404)).andExpect(jsonPath("$.message").value("Laptop 404 not found"));
    }

    @Test void badRequest() throws Exception {
        mvc.perform(get("/item/400")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Bad thing"));
    }

    @Test void wrongPathVariableType() throws Exception {
        mvc.perform(get("/item/abc")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value 'abc' for 'id'"));
    }

    @Test void missingParameter() throws Exception {
        mvc.perform(get("/search")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Missing required parameter 'q'"));
    }

    @Test void badQueryValuesHideJavaDetails() throws Exception {
        mvc.perform(get("/list?minRam=lots&sort=FOO")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.minRam").value("Invalid value 'lots'"))
                .andExpect(jsonPath("$.fieldErrors.sort").value("Invalid value 'FOO'"))
                .andExpect(jsonPath("$.fieldErrors.sort", not(containsString("java"))));
    }

    @Test void brokenJson() throws Exception {
        mvc.perform(post("/body").contentType(MediaType.APPLICATION_JSON).content("{bad"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request body is missing or is not valid JSON"));
    }

    @Test void beanValidation() throws Exception {
        mvc.perform(post("/body").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"nope\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test void wrongMethod() throws Exception {
        mvc.perform(post("/search")).andExpect(status().isMethodNotAllowed());
    }

    @Test void unexpectedErrorIsA500WithoutInternals() throws Exception {
        mvc.perform(get("/item/500")).andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Something went wrong on our side. Please try again."))
                .andExpect(jsonPath("$.message", not(containsString("secret"))));
    }
}
