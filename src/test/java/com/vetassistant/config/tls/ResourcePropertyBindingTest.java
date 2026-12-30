package com.vetassistant.config.tls;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;

class ResourcePropertyBindingTest {
    @Test
    void shouldBindComposeEnvironmentNamesForResourceCeilings() {
        Map<String, Object> environmentValues = new HashMap<>();
        environmentValues.put("VETASSISTANT_WHISPER_VRAMMIB", "4096");
        environmentValues.put("VETASSISTANT_BIELIK_VRAMMIB", "6144");
        environmentValues.put("VETASSISTANT_RESOURCES_HOSTRAMBUDGETMIB", "8192");
        environmentValues.put("VETASSISTANT_RESOURCES_JVMMINHEAPMIB", "256");
        environmentValues.put("VETASSISTANT_RESOURCES_JVMMAXHEAPMIB", "1280");
        environmentValues.put("VETASSISTANT_RESOURCES_ROOMCOUNT", "3");
        environmentValues.put("VETASSISTANT_RESOURCES_PCMBYTESPERROOM", "57600000");
        environmentValues.put("VETASSISTANT_RESOURCES_VADQUEUEBUDGETMIBPERROOM", "15");
        environmentValues.put("VETASSISTANT_RESOURCES_RTXDEVICEVRAMMIB", "12288");
        environmentValues.put("VETASSISTANT_RESOURCES_RTXVRAMCEILINGMIB", "10240");
        environmentValues.put("VETASSISTANT_RESOURCES_RTXSAFETYBUFFERMIB", "2048");

        StandardEnvironment environment = new StandardEnvironment();
        environment
                .getPropertySources()
                .replace(
                        "systemEnvironment",
                        new SystemEnvironmentPropertySource(
                                "systemEnvironment", environmentValues));
        ConfigurationPropertySources.attach(environment);
        VetAssistantProperties properties = new VetAssistantProperties();
        properties.getHardware().setProfile("rtx-cuda");
        properties.getWhisper().setComputePlacement(ComputePlacement.CUDA);
        properties.getBielik().setParallel(1);
        Binder.get(environment).bind("vetassistant", Bindable.ofInstance(properties));
        new InferencePropertiesValidator().validate(properties);

        assertThat(properties.getWhisper().getVramMiB()).isEqualTo(4096);
        assertThat(properties.getBielik().getVramMiB()).isEqualTo(6144);
        assertThat(properties.getResources().getHostRamBudgetMiB()).isEqualTo(8192);
        assertThat(properties.getResources().getThreeRoomAudioBytes()).isEqualTo(172_800_000L);
    }
}
