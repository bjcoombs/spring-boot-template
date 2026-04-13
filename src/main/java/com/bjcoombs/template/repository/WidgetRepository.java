package com.bjcoombs.template.repository;

import com.bjcoombs.template.entity.Widget;
import org.springframework.data.repository.CrudRepository;

public interface WidgetRepository extends CrudRepository<Widget, String> {}
