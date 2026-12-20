package com.messeflow.messeflowapi.exhibition.controller;

import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import java.lang.reflect.Method;
import java.util.Arrays;
import static org.junit.jupiter.api.Assertions.*;

class ExhibitionControllerTest {
    @Test
    void exposesOnlyTheTwoReadRoutes() {
        Method[] methods = ExhibitionController.class.getDeclaredMethods();

        assertEquals(2, Arrays.stream(methods).filter(method -> method.isAnnotationPresent(GetMapping.class)).count());
        assertTrue(Arrays.stream(methods).noneMatch(method -> method.isAnnotationPresent(PostMapping.class)));
        assertTrue(Arrays.stream(methods).noneMatch(method -> method.isAnnotationPresent(PutMapping.class)));
        assertTrue(Arrays.stream(methods).noneMatch(method -> method.isAnnotationPresent(DeleteMapping.class)));
    }
}
