package org.gradle.accessors.dm;

import org.gradle.api.NonNullApi;
import org.gradle.api.artifacts.ProjectDependency;
import org.gradle.api.internal.artifacts.dependencies.ProjectDependencyInternal;
import org.gradle.api.internal.artifacts.DefaultProjectDependencyFactory;
import org.gradle.api.internal.artifacts.dsl.dependencies.ProjectFinder;
import org.gradle.api.internal.catalog.DelegatingProjectDependency;
import org.gradle.api.internal.catalog.TypeSafeProjectDependencyFactory;
import javax.inject.Inject;

@NonNullApi
public class RootProjectAccessor extends TypeSafeProjectDependencyFactory {


    @Inject
    public RootProjectAccessor(DefaultProjectDependencyFactory factory, ProjectFinder finder) {
        super(factory, finder);
    }

    /**
     * Creates a project dependency on the project at path ":"
     */
    public EzeywayKMPProjectDependency getEzeywayKMP() { return new EzeywayKMPProjectDependency(getFactory(), create(":")); }

    /**
     * Creates a project dependency on the project at path ":shared"
     */
    public SharedProjectDependency getShared() { return new SharedProjectDependency(getFactory(), create(":shared")); }

    /**
     * Creates a project dependency on the project at path ":userApp"
     */
    public UserAppProjectDependency getUserApp() { return new UserAppProjectDependency(getFactory(), create(":userApp")); }

    /**
     * Creates a project dependency on the project at path ":vendorApp"
     */
    public VendorAppProjectDependency getVendorApp() { return new VendorAppProjectDependency(getFactory(), create(":vendorApp")); }

}
