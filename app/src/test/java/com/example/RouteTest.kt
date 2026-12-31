package com.example

import com.example.data.RouteService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RouteTest {
    @Test fun readsAnOsrmRoute() {
        val json = """{"code":"Ok","routes":[{"geometry":{"type":"LineString","coordinates":[[38.7618,9.0105],[38.7700,9.0150],[38.7884,8.9952]]},"distance":4210.5,"duration":605.0}]}"""
        val route = RouteService.parseOsrm(json)!!
        assertEquals(3, route.points.size)
        assertEquals(9.0105, route.points.first().lat, 1e-9)
        assertEquals(38.7618, route.points.first().lng, 1e-9)
        assertEquals(4.2105, route.km, 1e-9)
        assertEquals(10, route.minutes)
    }

    @Test fun badAnswersGiveNoRoute() {
        assertNull(RouteService.parseOsrm("""{"code":"NoRoute","routes":[]}"""))
        assertNull(RouteService.parseOsrm("""{"code":"Ok","routes":[{"geometry":{"coordinates":[[38.7,9.0]]}}]}"""))
        assertNull(RouteService.parseOsrm("not json"))
    }
}
