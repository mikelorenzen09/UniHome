package dk.via.unihome.grpc;

import static io.grpc.MethodDescriptor.generateFullMethodName;

/**
 */
@io.grpc.stub.annotations.GrpcGenerated
public final class ListingServiceGrpc {

  private ListingServiceGrpc() {}

  public static final java.lang.String SERVICE_NAME = "unihome.ListingService";

  // Static method descriptors that strictly reflect the proto.
  private static volatile io.grpc.MethodDescriptor<dk.via.unihome.grpc.CreateListingRequest,
      dk.via.unihome.grpc.Listing> getCreateListingMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "CreateListing",
      requestType = dk.via.unihome.grpc.CreateListingRequest.class,
      responseType = dk.via.unihome.grpc.Listing.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<dk.via.unihome.grpc.CreateListingRequest,
      dk.via.unihome.grpc.Listing> getCreateListingMethod() {
    io.grpc.MethodDescriptor<dk.via.unihome.grpc.CreateListingRequest, dk.via.unihome.grpc.Listing> getCreateListingMethod;
    if ((getCreateListingMethod = ListingServiceGrpc.getCreateListingMethod) == null) {
      synchronized (ListingServiceGrpc.class) {
        if ((getCreateListingMethod = ListingServiceGrpc.getCreateListingMethod) == null) {
          ListingServiceGrpc.getCreateListingMethod = getCreateListingMethod =
              io.grpc.MethodDescriptor.<dk.via.unihome.grpc.CreateListingRequest, dk.via.unihome.grpc.Listing>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "CreateListing"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  dk.via.unihome.grpc.CreateListingRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  dk.via.unihome.grpc.Listing.getDefaultInstance()))
              .setSchemaDescriptor(new ListingServiceMethodDescriptorSupplier("CreateListing"))
              .build();
        }
      }
    }
    return getCreateListingMethod;
  }

  private static volatile io.grpc.MethodDescriptor<dk.via.unihome.grpc.GetListingsRequest,
      dk.via.unihome.grpc.GetListingsResponse> getGetListingsMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "GetListings",
      requestType = dk.via.unihome.grpc.GetListingsRequest.class,
      responseType = dk.via.unihome.grpc.GetListingsResponse.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<dk.via.unihome.grpc.GetListingsRequest,
      dk.via.unihome.grpc.GetListingsResponse> getGetListingsMethod() {
    io.grpc.MethodDescriptor<dk.via.unihome.grpc.GetListingsRequest, dk.via.unihome.grpc.GetListingsResponse> getGetListingsMethod;
    if ((getGetListingsMethod = ListingServiceGrpc.getGetListingsMethod) == null) {
      synchronized (ListingServiceGrpc.class) {
        if ((getGetListingsMethod = ListingServiceGrpc.getGetListingsMethod) == null) {
          ListingServiceGrpc.getGetListingsMethod = getGetListingsMethod =
              io.grpc.MethodDescriptor.<dk.via.unihome.grpc.GetListingsRequest, dk.via.unihome.grpc.GetListingsResponse>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "GetListings"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  dk.via.unihome.grpc.GetListingsRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  dk.via.unihome.grpc.GetListingsResponse.getDefaultInstance()))
              .setSchemaDescriptor(new ListingServiceMethodDescriptorSupplier("GetListings"))
              .build();
        }
      }
    }
    return getGetListingsMethod;
  }

  private static volatile io.grpc.MethodDescriptor<dk.via.unihome.grpc.GetListingRequest,
      dk.via.unihome.grpc.Listing> getGetListingMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "GetListing",
      requestType = dk.via.unihome.grpc.GetListingRequest.class,
      responseType = dk.via.unihome.grpc.Listing.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<dk.via.unihome.grpc.GetListingRequest,
      dk.via.unihome.grpc.Listing> getGetListingMethod() {
    io.grpc.MethodDescriptor<dk.via.unihome.grpc.GetListingRequest, dk.via.unihome.grpc.Listing> getGetListingMethod;
    if ((getGetListingMethod = ListingServiceGrpc.getGetListingMethod) == null) {
      synchronized (ListingServiceGrpc.class) {
        if ((getGetListingMethod = ListingServiceGrpc.getGetListingMethod) == null) {
          ListingServiceGrpc.getGetListingMethod = getGetListingMethod =
              io.grpc.MethodDescriptor.<dk.via.unihome.grpc.GetListingRequest, dk.via.unihome.grpc.Listing>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "GetListing"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  dk.via.unihome.grpc.GetListingRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  dk.via.unihome.grpc.Listing.getDefaultInstance()))
              .setSchemaDescriptor(new ListingServiceMethodDescriptorSupplier("GetListing"))
              .build();
        }
      }
    }
    return getGetListingMethod;
  }

  /**
   * Creates a new async stub that supports all call types for the service
   */
  public static ListingServiceStub newStub(io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<ListingServiceStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<ListingServiceStub>() {
        @java.lang.Override
        public ListingServiceStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new ListingServiceStub(channel, callOptions);
        }
      };
    return ListingServiceStub.newStub(factory, channel);
  }

  /**
   * Creates a new blocking-style stub that supports all types of calls on the service
   */
  public static ListingServiceBlockingV2Stub newBlockingV2Stub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<ListingServiceBlockingV2Stub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<ListingServiceBlockingV2Stub>() {
        @java.lang.Override
        public ListingServiceBlockingV2Stub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new ListingServiceBlockingV2Stub(channel, callOptions);
        }
      };
    return ListingServiceBlockingV2Stub.newStub(factory, channel);
  }

  /**
   * Creates a new blocking-style stub that supports unary and streaming output calls on the service
   */
  public static ListingServiceBlockingStub newBlockingStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<ListingServiceBlockingStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<ListingServiceBlockingStub>() {
        @java.lang.Override
        public ListingServiceBlockingStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new ListingServiceBlockingStub(channel, callOptions);
        }
      };
    return ListingServiceBlockingStub.newStub(factory, channel);
  }

  /**
   * Creates a new ListenableFuture-style stub that supports unary calls on the service
   */
  public static ListingServiceFutureStub newFutureStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<ListingServiceFutureStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<ListingServiceFutureStub>() {
        @java.lang.Override
        public ListingServiceFutureStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new ListingServiceFutureStub(channel, callOptions);
        }
      };
    return ListingServiceFutureStub.newStub(factory, channel);
  }

  /**
   */
  public interface AsyncService {

    /**
     */
    default void createListing(dk.via.unihome.grpc.CreateListingRequest request,
        io.grpc.stub.StreamObserver<dk.via.unihome.grpc.Listing> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getCreateListingMethod(), responseObserver);
    }

    /**
     */
    default void getListings(dk.via.unihome.grpc.GetListingsRequest request,
        io.grpc.stub.StreamObserver<dk.via.unihome.grpc.GetListingsResponse> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getGetListingsMethod(), responseObserver);
    }

    /**
     */
    default void getListing(dk.via.unihome.grpc.GetListingRequest request,
        io.grpc.stub.StreamObserver<dk.via.unihome.grpc.Listing> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getGetListingMethod(), responseObserver);
    }
  }

  /**
   * Base class for the server implementation of the service ListingService.
   */
  public static abstract class ListingServiceImplBase
      implements io.grpc.BindableService, AsyncService {

    @java.lang.Override public final io.grpc.ServerServiceDefinition bindService() {
      return ListingServiceGrpc.bindService(this);
    }
  }

  /**
   * A stub to allow clients to do asynchronous rpc calls to service ListingService.
   */
  public static final class ListingServiceStub
      extends io.grpc.stub.AbstractAsyncStub<ListingServiceStub> {
    private ListingServiceStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected ListingServiceStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new ListingServiceStub(channel, callOptions);
    }

    /**
     */
    public void createListing(dk.via.unihome.grpc.CreateListingRequest request,
        io.grpc.stub.StreamObserver<dk.via.unihome.grpc.Listing> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getCreateListingMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     */
    public void getListings(dk.via.unihome.grpc.GetListingsRequest request,
        io.grpc.stub.StreamObserver<dk.via.unihome.grpc.GetListingsResponse> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getGetListingsMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     */
    public void getListing(dk.via.unihome.grpc.GetListingRequest request,
        io.grpc.stub.StreamObserver<dk.via.unihome.grpc.Listing> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getGetListingMethod(), getCallOptions()), request, responseObserver);
    }
  }

  /**
   * A stub to allow clients to do synchronous rpc calls to service ListingService.
   */
  public static final class ListingServiceBlockingV2Stub
      extends io.grpc.stub.AbstractBlockingStub<ListingServiceBlockingV2Stub> {
    private ListingServiceBlockingV2Stub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected ListingServiceBlockingV2Stub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new ListingServiceBlockingV2Stub(channel, callOptions);
    }

    /**
     */
    public dk.via.unihome.grpc.Listing createListing(dk.via.unihome.grpc.CreateListingRequest request) throws io.grpc.StatusException {
      return io.grpc.stub.ClientCalls.blockingV2UnaryCall(
          getChannel(), getCreateListingMethod(), getCallOptions(), request);
    }

    /**
     */
    public dk.via.unihome.grpc.GetListingsResponse getListings(dk.via.unihome.grpc.GetListingsRequest request) throws io.grpc.StatusException {
      return io.grpc.stub.ClientCalls.blockingV2UnaryCall(
          getChannel(), getGetListingsMethod(), getCallOptions(), request);
    }

    /**
     */
    public dk.via.unihome.grpc.Listing getListing(dk.via.unihome.grpc.GetListingRequest request) throws io.grpc.StatusException {
      return io.grpc.stub.ClientCalls.blockingV2UnaryCall(
          getChannel(), getGetListingMethod(), getCallOptions(), request);
    }
  }

  /**
   * A stub to allow clients to do limited synchronous rpc calls to service ListingService.
   */
  public static final class ListingServiceBlockingStub
      extends io.grpc.stub.AbstractBlockingStub<ListingServiceBlockingStub> {
    private ListingServiceBlockingStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected ListingServiceBlockingStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new ListingServiceBlockingStub(channel, callOptions);
    }

    /**
     */
    public dk.via.unihome.grpc.Listing createListing(dk.via.unihome.grpc.CreateListingRequest request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getCreateListingMethod(), getCallOptions(), request);
    }

    /**
     */
    public dk.via.unihome.grpc.GetListingsResponse getListings(dk.via.unihome.grpc.GetListingsRequest request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getGetListingsMethod(), getCallOptions(), request);
    }

    /**
     */
    public dk.via.unihome.grpc.Listing getListing(dk.via.unihome.grpc.GetListingRequest request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getGetListingMethod(), getCallOptions(), request);
    }
  }

  /**
   * A stub to allow clients to do ListenableFuture-style rpc calls to service ListingService.
   */
  public static final class ListingServiceFutureStub
      extends io.grpc.stub.AbstractFutureStub<ListingServiceFutureStub> {
    private ListingServiceFutureStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected ListingServiceFutureStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new ListingServiceFutureStub(channel, callOptions);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<dk.via.unihome.grpc.Listing> createListing(
        dk.via.unihome.grpc.CreateListingRequest request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getCreateListingMethod(), getCallOptions()), request);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<dk.via.unihome.grpc.GetListingsResponse> getListings(
        dk.via.unihome.grpc.GetListingsRequest request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getGetListingsMethod(), getCallOptions()), request);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<dk.via.unihome.grpc.Listing> getListing(
        dk.via.unihome.grpc.GetListingRequest request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getGetListingMethod(), getCallOptions()), request);
    }
  }

  private static final int METHODID_CREATE_LISTING = 0;
  private static final int METHODID_GET_LISTINGS = 1;
  private static final int METHODID_GET_LISTING = 2;

  private static final class MethodHandlers<Req, Resp> implements
      io.grpc.stub.ServerCalls.UnaryMethod<Req, Resp>,
      io.grpc.stub.ServerCalls.ServerStreamingMethod<Req, Resp>,
      io.grpc.stub.ServerCalls.ClientStreamingMethod<Req, Resp>,
      io.grpc.stub.ServerCalls.BidiStreamingMethod<Req, Resp> {
    private final AsyncService serviceImpl;
    private final int methodId;

    MethodHandlers(AsyncService serviceImpl, int methodId) {
      this.serviceImpl = serviceImpl;
      this.methodId = methodId;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("unchecked")
    public void invoke(Req request, io.grpc.stub.StreamObserver<Resp> responseObserver) {
      switch (methodId) {
        case METHODID_CREATE_LISTING:
          serviceImpl.createListing((dk.via.unihome.grpc.CreateListingRequest) request,
              (io.grpc.stub.StreamObserver<dk.via.unihome.grpc.Listing>) responseObserver);
          break;
        case METHODID_GET_LISTINGS:
          serviceImpl.getListings((dk.via.unihome.grpc.GetListingsRequest) request,
              (io.grpc.stub.StreamObserver<dk.via.unihome.grpc.GetListingsResponse>) responseObserver);
          break;
        case METHODID_GET_LISTING:
          serviceImpl.getListing((dk.via.unihome.grpc.GetListingRequest) request,
              (io.grpc.stub.StreamObserver<dk.via.unihome.grpc.Listing>) responseObserver);
          break;
        default:
          throw new AssertionError();
      }
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("unchecked")
    public io.grpc.stub.StreamObserver<Req> invoke(
        io.grpc.stub.StreamObserver<Resp> responseObserver) {
      switch (methodId) {
        default:
          throw new AssertionError();
      }
    }
  }

  public static final io.grpc.ServerServiceDefinition bindService(AsyncService service) {
    return io.grpc.ServerServiceDefinition.builder(getServiceDescriptor())
        .addMethod(
          getCreateListingMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              dk.via.unihome.grpc.CreateListingRequest,
              dk.via.unihome.grpc.Listing>(
                service, METHODID_CREATE_LISTING)))
        .addMethod(
          getGetListingsMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              dk.via.unihome.grpc.GetListingsRequest,
              dk.via.unihome.grpc.GetListingsResponse>(
                service, METHODID_GET_LISTINGS)))
        .addMethod(
          getGetListingMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              dk.via.unihome.grpc.GetListingRequest,
              dk.via.unihome.grpc.Listing>(
                service, METHODID_GET_LISTING)))
        .build();
  }

  private static abstract class ListingServiceBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoFileDescriptorSupplier, io.grpc.protobuf.ProtoServiceDescriptorSupplier {
    ListingServiceBaseDescriptorSupplier() {}

    @java.lang.Override
    public com.google.protobuf.Descriptors.FileDescriptor getFileDescriptor() {
      return dk.via.unihome.grpc.UniHome.getDescriptor();
    }

    @java.lang.Override
    public com.google.protobuf.Descriptors.ServiceDescriptor getServiceDescriptor() {
      return getFileDescriptor().findServiceByName("ListingService");
    }
  }

  private static final class ListingServiceFileDescriptorSupplier
      extends ListingServiceBaseDescriptorSupplier {
    ListingServiceFileDescriptorSupplier() {}
  }

  private static final class ListingServiceMethodDescriptorSupplier
      extends ListingServiceBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoMethodDescriptorSupplier {
    private final java.lang.String methodName;

    ListingServiceMethodDescriptorSupplier(java.lang.String methodName) {
      this.methodName = methodName;
    }

    @java.lang.Override
    public com.google.protobuf.Descriptors.MethodDescriptor getMethodDescriptor() {
      return getServiceDescriptor().findMethodByName(methodName);
    }
  }

  private static volatile io.grpc.ServiceDescriptor serviceDescriptor;

  public static io.grpc.ServiceDescriptor getServiceDescriptor() {
    io.grpc.ServiceDescriptor result = serviceDescriptor;
    if (result == null) {
      synchronized (ListingServiceGrpc.class) {
        result = serviceDescriptor;
        if (result == null) {
          serviceDescriptor = result = io.grpc.ServiceDescriptor.newBuilder(SERVICE_NAME)
              .setSchemaDescriptor(new ListingServiceFileDescriptorSupplier())
              .addMethod(getCreateListingMethod())
              .addMethod(getGetListingsMethod())
              .addMethod(getGetListingMethod())
              .build();
        }
      }
    }
    return result;
  }
}
