// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2023-2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.style.neo;

import com.google.appinventor.client.explorer.project.Project;
import com.google.appinventor.client.explorer.youngandroid.ProjectList;

public class ProjectListNeo extends ProjectList {
  @Override
  public ProjectListItemNeo createProjectListItem(Project p) {
    return new ProjectListItemNeo(p);
  }
}
