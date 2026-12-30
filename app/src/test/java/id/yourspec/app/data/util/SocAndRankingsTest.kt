package id.yourspec.app.data.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SocAndRankingsTest {

    @Test
    fun socDatabase_matchesSnapdragonAndMediaTek() {
        val sd = SocDatabase.lookup("SM8650-AB", "pineapple")
        assertNotNull(sd)
        assertEquals("Snapdragon 8 Gen 3", sd!!.commercialName)
        assertEquals("Adreno 750", sd.gpu)

        val d9400 = SocDatabase.lookup("MT6991")
        assertNotNull(d9400)
        assertEquals("Dimensity 9400", d9400!!.commercialName)

        val d9500s = SocDatabase.lookup("MT6991Z/SCZB (MT6991)")
        assertNotNull(d9500s)
        assertEquals("Dimensity 9500s", d9500s!!.commercialName)

        assertEquals("MEDIATEK", BrandInfo.resolveSocVendor("MediaTek", "MT6991Z").badgeText)
        assertEquals("arm", BrandInfo.resolveGpuVendor("Mali-G925-Immortalis MC11", "MediaTek").badgeText)

        assertNull(SocDatabase.lookup("unknown_chip_xyz"))
    }

    @Test
    fun benchmarkRankings_classifiesExpectedTiers() {
        assertEquals("Flagship class (local ref.)", BenchmarkRankings.classifyCpuTier(6400))
        assertEquals("Upper Mid-Range class (local ref.)", BenchmarkRankings.classifyCpuTier(3500))
        assertEquals("Entry-Level class (local ref.)", BenchmarkRankings.classifyCpuTier(900))
    }
}
