
package com.RentFlow.config;

import org.modelmapper.ModelMapper;
import org.modelmapper.TypeMap;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.RentFlow.dto.response.PropertyResponseDTO;
import com.RentFlow.entity.Property;

@Configuration
public class ModelMapperConfig {

    @Bean
    public ModelMapper modelMapper() {

        ModelMapper modelMapper = new ModelMapper();

        // Ignore ambiguous implicit mappings instead of failing
        // during application startup.
        modelMapper.getConfiguration()
                .setAmbiguityIgnored(true);

        TypeMap<Property, PropertyResponseDTO> propertyTypeMap =
                modelMapper.createTypeMap(
                        Property.class,
                        PropertyResponseDTO.class);

        propertyTypeMap.addMappings(mapper -> {
            mapper.skip(PropertyResponseDTO::setOwnerName);
            mapper.skip(PropertyResponseDTO::setOwnerId);
        });

        return modelMapper;
    }
}
