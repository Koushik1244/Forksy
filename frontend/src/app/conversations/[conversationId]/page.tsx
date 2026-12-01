import { Suspense } from "react";

import { ConversationPage } from "@/components/conversation-page";

interface ConversationRouteProps {
  params: Promise<{ conversationId: string }>;
}

async function ConversationContent({ params }: ConversationRouteProps) {
  const { conversationId } = await params;
  return <ConversationPage conversationId={conversationId} />;
}

export default function ConversationRoute({
  params,
}: ConversationRouteProps) {
  return (
    <Suspense
      fallback={
        <main className="page-content">
          <p className="status-message" role="status">
            Loading conversation…
          </p>
        </main>
      }
    >
      <ConversationContent params={params} />
    </Suspense>
  );
}
